import { ptBR, message } from '../i18n/pt-BR';
import { WorkspaceIcon as Icon } from './workspace-icon';

export function SongAssociationStatus({ state, title, busy, onRetry }: {
  state?: 'queued' | 'loading' | 'linked' | 'incomplete' | 'missing' | 'failed'; title: string; busy: boolean; onRetry: () => void;
}) {
  if (!state) return null;
  const copy = ptBR.guest;
  const descriptions = { queued: copy.associationQueued, loading: copy.associationLoading, linked: copy.associationLinked, incomplete: copy.associationIncomplete, missing: copy.associationMissing, failed: copy.associationFailed };
  const retry = state === 'failed' || state === 'queued' && !busy;
  return <button type="button" className={`btn !px-3 disabled:opacity-100 ${state === 'failed' ? '!border-red-200 !text-red-700' : '!text-muted'}`} disabled={!retry || busy} onClick={onRetry} title={descriptions[state]} aria-label={retry ? message(copy.associationRetry, { title }) : message(copy.associationStatus, { state: descriptions[state], title })}>
    <Icon name={state === 'loading' || state === 'queued' ? 'loader' : state === 'linked' ? 'check' : state === 'missing' ? 'close' : state === 'incomplete' ? 'warning' : 'retry'} className={state === 'loading' ? 'motion-safe:animate-spin' : undefined} />
  </button>;
}
