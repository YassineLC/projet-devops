import { useEffect, useState } from 'react'
import { api, type Statistiques } from '@/api'
import { Skeleton } from '@/components/ui/skeleton'

// Les chiffres viennent du service statistiques, alimenté par les événements d'emprunt :
// ils peuvent avoir quelques secondes de retard sur la réalité (cohérence à terme).
export function PageStatistiques() {
  const [stats, setStats] = useState<Statistiques | null>(null)
  const [erreur, setErreur] = useState<string | null>(null)

  useEffect(() => {
    const charger = () => {
      api
        .statistiques()
        .then((s) => {
          setStats(s)
          setErreur(null)
        })
        .catch((e: Error) => setErreur(e.message))
    }
    charger()
    const intervalle = setInterval(charger, 5000)
    return () => clearInterval(intervalle)
  }, [])

  if (erreur && !stats) {
    return (
      <p role="alert" className="text-destructive">
        Les statistiques ne répondent pas ({erreur}). Réessayez dans un instant.
      </p>
    )
  }

  if (!stats) {
    return (
      <div className="grid gap-4 sm:grid-cols-3">
        {Array.from({ length: 3 }, (_, i) => (
          <Skeleton key={i} className="h-28" />
        ))}
      </div>
    )
  }

  const chiffres = [
    { libelle: 'Emprunts au total', valeur: stats.totalEmprunts },
    { libelle: 'En cours', valeur: stats.enCours },
    { libelle: 'En retard', valeur: stats.enRetard, alerte: stats.enRetard > 0 },
  ]

  return (
    <section className="grid gap-12">
      <dl className="grid gap-4 sm:grid-cols-3">
        {chiffres.map((c) => (
          <div key={c.libelle} className="rounded-md border border-border bg-card p-5">
            <dt className="text-sm text-muted-foreground">{c.libelle}</dt>
            <dd className={`mt-1 font-heading text-4xl font-semibold tabular-nums ${c.alerte ? 'text-retard' : ''}`}>
              {c.valeur}
            </dd>
          </div>
        ))}
      </dl>

      <div>
        <h2 className="mb-6 font-heading text-2xl font-semibold">Les plus empruntés</h2>
        {stats.livresPopulaires.length === 0 ? (
          <p className="text-muted-foreground">Aucun emprunt pour l'instant. Empruntez un livre dans le catalogue.</p>
        ) : (
          <ol className="etagere">
            {stats.livresPopulaires.map((livre) => (
              <li key={livre.livreId}>
                <div className="couverture">
                  {livre.couvertureUrl ? (
                    <img src={livre.couvertureUrl} alt="" loading="lazy" />
                  ) : (
                    <span className="couverture-vide">{livre.titre}</span>
                  )}
                </div>
                <h3 className="mt-3 font-heading text-[0.95rem] leading-snug font-semibold">{livre.titre}</h3>
                <p className="text-sm text-muted-foreground">{livre.auteurs ?? 'Auteur inconnu'}</p>
                <p className="mt-1 text-sm font-semibold">
                  {livre.nbEmprunts} emprunt{livre.nbEmprunts > 1 ? 's' : ''}
                </p>
              </li>
            ))}
          </ol>
        )}
      </div>
    </section>
  )
}
