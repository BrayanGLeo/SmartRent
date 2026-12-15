import { CartItem, Machine } from '../models';

export function resolveMachineImage(
  source: Pick<CartItem, 'machineName' | 'machine'> | Partial<Machine> | null | undefined
): string {
  if (!source) {
    return '/images/cat-320.jpg';
  }

  const machine: Partial<Machine> | undefined =
    'machine' in source && source.machine ? source.machine : (source as Partial<Machine>);

  if (machine?.imageUrl) {
    return machine.imageUrl;
  }

  const rawName = ('machineName' in source ? source.machineName : undefined) || machine?.name || '';
  const name = rawName.toLowerCase();
  const sku = (machine?.sku || machine?.serialNumber || '').toLowerCase();

  if (name.includes('cat') || name.includes('320') || sku.includes('cat-320')) return '/images/cat-320.jpg';
  if (name.includes('deere') || name.includes('310') || sku.includes('jd-310')) return '/images/jd-310l.jpg';
  if (name.includes('bomag') || name.includes('211') || sku.includes('bmg')) return '/images/bomag-bw211.jpg';
  if (name.includes('makita') || sku.includes('mak')) return '/images/makita-18v.jpg';
  if (name.includes('bosch') || name.includes('gsh') || sku.includes('bos')) return '/images/bosch-gsh11e.jpg';
  if (name.includes('dewalt') || name.includes('circular') || sku.includes('dw')) return '/images/dewalt-dwe575.jpg';
  if (name.includes('jlg') || name.includes('450') || sku.includes('jlg')) return '/images/jlg-450aj.jpg';
  if (name.includes('yale') || name.includes('montacargas') || sku.includes('yal')) return '/images/yale-3t.jpg';
  if (name.includes('cummins') || sku.includes('cum')) return '/images/cummins-50kva.jpg';
  if (name.includes('eu22') || name.includes('inverter') || sku.includes('hon-eu')) return '/images/honda-eu2200i.jpg';
  if (name.includes('sullair') || name.includes('185') || sku.includes('sul')) return '/images/sullair-185.jpg';
  if (name.includes('husqvarna') || name.includes('motosierra') || sku.includes('hus')) return '/images/husqvarna-450.jpg';
  if (name.includes('hrn') || name.includes('pasto') || name.includes('césped') || sku.includes('hon-cp')) return '/images/honda-hrn216.jpg';

  const catRaw = machine?.category;
  const cat = (catRaw ? (typeof catRaw === 'string' ? catRaw : catRaw.name || '') : '').toLowerCase();
  if (cat.includes('pesada') || cat.includes('excav')) return '/images/cat-320.jpg';
  if (cat.includes('elevación') || cat.includes('grúa') || cat.includes('yale')) return '/images/jlg-450aj.jpg';
  if (cat.includes('generador') || cat.includes('energía') || cat.includes('compresor')) return '/images/cummins-50kva.jpg';
  if (cat.includes('eléctrica') || cat.includes('herramienta')) return '/images/makita-18v.jpg';
  if (cat.includes('jardín') || cat.includes('paisajismo')) return '/images/husqvarna-450.jpg';

  return '/images/cat-320.jpg';
}
