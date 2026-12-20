import { Cpu, Database, Leaf, type LucideIcon } from 'lucide-react'
import { modeLabels, MODES, type Mode } from '@/lib/api/types'

export type UseCase = 'products' | 'suppliers' | 'category-insights'

export interface NavItem {
  mode: Mode
  useCase: UseCase
  path: string
  /** Voce del menù: la tecnologia dimostrata. */
  title: string
  /** Entity o use case gestito dalla pagina. */
  entity: string
  description: string
  icon: LucideIcon
}

export interface NavGroup {
  mode: Mode
  label: string
  items: NavItem[]
}

const useCases: Array<Omit<NavItem, 'mode' | 'path'>> = [
  {
    useCase: 'products',
    title: 'CRUD PostgreSQL',
    entity: 'Prodotti',
    description: 'Ricerca paginata, filtri, creazione, modifica ed eliminazione di prodotti su PostgreSQL.',
    icon: Database,
  },
  {
    useCase: 'suppliers',
    title: 'CRUD MongoDB',
    entity: 'Fornitori',
    description: 'Ricerca paginata, filtri, creazione, modifica ed eliminazione di fornitori su MongoDB.',
    icon: Leaf,
  },
  {
    useCase: 'category-insights',
    title: 'Multithreading',
    entity: 'Category insights',
    description:
      'Statistiche dal database e simulazione Monte Carlo della domanda calcolate in parallelo per una categoria.',
    icon: Cpu,
  },
]

export const navGroups: NavGroup[] = MODES.map((mode) => ({
  mode,
  label: modeLabels[mode],
  items: useCases.map((item) => ({ ...item, mode, path: `/${mode}/${item.useCase}` })),
}))

export const navItems: NavItem[] = navGroups.flatMap((group) => group.items)

export function findNavItem(pathname: string): NavItem | undefined {
  return navItems.find((item) => pathname === item.path || pathname.startsWith(`${item.path}/`))
}
