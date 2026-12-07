export type Livre = {
  id: number
  isbn: string | null
  titre: string
  auteurs: string | null
  annee: number | null
  couvertureUrl: string | null
  exemplairesTotal: number
  exemplairesDisponibles: number
}

export type PageLivres = {
  contenu: Livre[]
  page: number
  taille: number
  totalElements: number
  totalPages: number
}

export const TAILLE_PAGE = 20

export type Statut = 'EN_COURS' | 'EN_RETARD' | 'RENDU'

export type Emprunt = {
  id: number
  livreId: number
  titreLivre: string
  emprunteur: string
  dateEmprunt: string
  dateRetourPrevue: string
  dateRetour: string | null
  statut: Statut
}

async function appel<T>(url: string, init?: RequestInit): Promise<T> {
  const reponse = await fetch(url, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  })
  if (!reponse.ok) {
    const corps = await reponse.json().catch(() => null)
    throw new Error(corps?.erreur ?? `Le serveur a répondu ${reponse.status}`)
  }
  return reponse.json() as Promise<T>
}

export type LivrePopulaire = {
  livreId: number
  titre: string
  auteurs: string | null
  couvertureUrl: string | null
  nbEmprunts: number
}

export type Statistiques = {
  totalEmprunts: number
  enCours: number
  enRetard: number
  livresPopulaires: LivrePopulaire[]
}

export const api = {
  statistiques: () => appel<Statistiques>('/api/statistiques'),
  livres: (q: string, page: number) =>
    appel<PageLivres>(`/api/livres?q=${encodeURIComponent(q)}&page=${page}&taille=${TAILLE_PAGE}`),
  emprunter: (livreId: number, emprunteur: string) =>
    appel<Emprunt>('/api/emprunts', { method: 'POST', body: JSON.stringify({ livreId, emprunteur }) }),
  emprunts: (emprunteur: string) =>
    appel<Emprunt[]>(`/api/emprunts?emprunteur=${encodeURIComponent(emprunteur)}`),
  rendre: (id: number) => appel<Emprunt>(`/api/emprunts/${id}/retour`, { method: 'POST' }),
}

export function dateFr(iso: string) {
  return new Date(iso).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
}
