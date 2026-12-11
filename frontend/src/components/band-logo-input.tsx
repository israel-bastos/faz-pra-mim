import { ChangeEvent, useEffect, useRef, useState } from 'react';
import Image from 'next/image';
import { isSupportedBandLogo } from '../band-logo';
import { ptBR } from '../i18n/pt-BR';

const copy = ptBR.guest;

export function BandLogoInput({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const request = useRef(0);
  useEffect(() => () => { request.current += 1; }, []);

  async function selectLogo(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = '';
    if (!file) return;
    const version = ++request.current;
    setError(''); setLoading(false);
    if (!isSupportedBandLogo(file)) { setError(copy.logoInvalid); return; }
    setLoading(true);
    try {
      const data = await new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result));
        reader.onerror = reject;
        reader.readAsDataURL(file);
      });
      const image = new window.Image();
      image.src = data;
      await image.decode();
      if (request.current === version) onChange(data);
    } catch {
      if (request.current === version) setError(copy.logoInvalid);
    } finally {
      if (request.current === version) setLoading(false);
    }
  }

  return <div className="mt-5 grid gap-3 border-t border-line pt-5">
    <label className="field-label">{copy.bandLogo}<input type="file" accept=".png,.jpg,.jpeg,.webp,image/png,image/jpeg,image/webp" className="min-h-12 w-full min-w-0 rounded-xl border border-line p-3 text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-canvas file:px-3 file:py-2" aria-describedby="logo-help" onChange={selectLogo} /></label>
    <p id="logo-help" className="text-xs leading-relaxed text-muted">{copy.logoHelp}</p>
    {loading ? <p role="status" className="text-xs text-muted">{copy.logoLoading}</p> : null}
    {error ? <p role="alert" className="guest-error">{error}</p> : null}
    {value ? <div className="flex items-center justify-between gap-3"><Image src={value} alt={copy.logoPreview} unoptimized width={128} height={64} className="h-16 w-32 object-contain object-left" /><button type="button" className="btn" onClick={() => { request.current += 1; setLoading(false); setError(''); onChange(''); }}>{copy.removeLogo}</button></div> : null}
  </div>;
}
