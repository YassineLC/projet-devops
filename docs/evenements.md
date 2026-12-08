# Événements (modèle `charroux/EventDrivenArchitecture`)

```text
POST /api/emprunts ─► emprunts : emprunt + ligne outbox (1 transaction PostgreSQL)
                      relais outbox ─► RabbitMQ  bibliotheque.evenements (topic, durable)
                                          └─ emprunt.*.v1 ─► statistiques.emprunts (durable) ─► statistiques
                                                              └─ échec ─► bibliotheque.dlx ─► statistiques.emprunts.dlq
```

Contrats : `contracts/events/emprunt-enregistre/v1`, `contracts/events/emprunt-rendu/v1` (JSON Schema + exemple).

## Garanties par frontière

| Frontière | Mécanisme | Ce qui reste possible |
|---|---|---|
| Emprunt → outbox | même transaction PostgreSQL | rien de perdu : pas d'événement sans emprunt, ni l'inverse |
| Outbox → RabbitMQ | relais toutes les 1 s, publisher confirm, marqué publié après confirmation, `SKIP LOCKED` | doublon si crash entre confirm et marquage (même `eventId`) |
| RabbitMQ | exchange et queue durables, messages persistants | perte si le volume du broker est perdu (1 seul nœud) |
| RabbitMQ → statistiques | ack après la transaction locale, prefetch 10 | redélivrance après crash |
| Statistiques | `processed_events (event_id, consumer_name)` unique, même transaction que la vue | aucun : un seul effet métier par `eventId` |
| Ordre | vue tolérante au désordre (`EmpruntRendu` avant `EmpruntEnregistre`) | — |

Livraison **au moins une fois** + consommateur **idempotent** = un seul effet métier. « Exactly once » n'est pas revendiqué.

## Classement des erreurs (consommateur)

| Erreur | Exemple | Traitement |
|---|---|---|
| Définitive | JSON illisible, champ manquant, version ≠ 1 | DLQ **immédiate**, sans nouvel essai, en-têtes `x-erreur-categorie`, `x-erreur-message`, `x-consommateur`, `x-rejete-le` |
| Passagère | base indisponible | 3 essais (backoff 1 s puis 2 s), puis DLQ par le broker (en-tête `x-death`) |
| Doublon | même `eventId` redélivré | ignoré, acquitté |

## Droits RabbitMQ (un compte par service)

| Compte | configure | write | read |
|---|---|---|---|
| `emprunts` | `bibliotheque.evenements` | `bibliotheque.evenements` | — |
| `statistiques` | ses queues, l'exchange, le DLX | ses queues, le DLX | ses queues, l'exchange, le DLX |
| `admin` | tout (exploitation uniquement) | tout | tout |

AMQP limité à `emprunts` et `statistiques` (AuthorizationPolicy Istio + NetworkPolicy, mTLS).
Données : aucune donnée personnelle dans les événements (l'emprunteur n'est pas transmis), DLQ comprise.

## Corrélation

`X-Correlation-Id` (sinon `x-request-id` de la gateway Istio) → logs d'emprunts → colonne `correlation_id` de l'outbox → propriété `correlationId` du message → logs de statistiques → DLQ.

## Outbox : polling ou CDC

Polling retenu : simple, sans composant supplémentaire, débogable en local. CDC (Debezium) seulement si la latence de 1 s ou la charge du polling deviennent un problème.

## Évolution des contrats

Changement compatible (champ optionnel ajouté) : même version. Changement cassant : `v2` avec nouvelle routing key `emprunt.*.v2`, publication v1 + v2 pendant la migration, consommateurs migrés un par un, v1 retirée quand plus aucune queue n'est liée à `emprunt.*.v1`. Tant qu'un consommateur ne connaît pas une version, il la rejette en DLQ (testé).

## Runbook DLQ

```powershell
kubectl -n bibliotheque exec rabbitmq-0 -c rabbitmq -- rabbitmqctl list_queues name messages consumers
kubectl -n bibliotheque port-forward svc/rabbitmq 15672:15672          # interface : http://localhost:15672
$u = "admin"; $p = kubectl -n bibliotheque get secret rabbitmq-admin -o jsonpath='{.data.password}' | % { [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($_)) }
# Inspecter sans retirer (messages remis en file)
curl.exe -s -u "${u}:${p}" -H "content-type: application/json" -X POST http://localhost:15672/api/queues/%2F/statistiques.emprunts.dlq/get -d '{\"count\":10,\"ackmode\":\"ack_requeue_true\",\"encoding\":\"auto\"}'
```

1. **Inspecter** : lire `x-erreur-categorie`, `x-erreur-message`, `messageId`, `correlationId`, puis retrouver la requête d'origine dans les logs avec la corrélation.
2. **Décider** :
   - erreur passagère corrigée : **rejouer** (republier le corps tel quel sur `bibliotheque.evenements` avec sa routing key, sans risque grâce à l'idempotence) ;
   - version non supportée : **attendre** le déploiement d'un consommateur compatible (condition d'arrêt : ne pas rejouer avant) ;
   - message illisible : **jeter** après analyse (`ackmode: ack_requeue_false`).
3. **Vérifier** : DLQ vide, statistiques cohérentes avec emprunts.
