import { describe, expect, it } from 'vitest'
import { bornes, periodeDuJour } from '../periode'

describe('bornes', () => {
  it('couvre un jour, un mois ou un trimestre entier', () => {
    expect(bornes('date', '2026-06-15', '')).toEqual({ du: '2026-06-15', au: '2026-06-15' })
    expect(bornes('mois', '2028-02', '')).toEqual({ du: '2028-02-01', au: '2028-02-29' })
    expect(bornes('trimestre', '2026-T1', '')).toEqual({ du: '2026-01-01', au: '2026-03-31' })
    expect(bornes('trimestre', '2026-T4', '')).toEqual({ du: '2026-10-01', au: '2026-12-31' })
  })

  it('accepte une période personnalisée, même ouverte', () => {
    expect(bornes('plage-mois', '2026-11', '2027-02')).toEqual({
      du: '2026-11-01',
      au: '2027-02-28',
    })
    expect(bornes('dates', '2026-06-15', '')).toEqual({ du: '2026-06-15', au: '' })
  })

  it('ignore une année en cours de frappe et l’absence de période', () => {
    expect(bornes('dates', '0020-06-15', '')).toEqual({ du: '', au: '' })
    expect(bornes('', '', '')).toEqual({ du: '', au: '' })
  })
})

describe('periodeDuJour', () => {
  it('propose la période courante', () => {
    const jour = new Date(2026, 8, 5)
    expect(periodeDuJour('date', jour).debut).toBe('2026-09-05')
    expect(periodeDuJour('mois', jour).debut).toBe('2026-09')
    expect(periodeDuJour('trimestre', jour).debut).toBe('2026-T3')
  })
})
