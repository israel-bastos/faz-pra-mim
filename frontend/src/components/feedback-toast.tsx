import { ptBR } from '../i18n/pt-BR';
import { WorkspaceIcon as Icon } from './workspace-icon';

export type Feedback = { message: string; kind: 'error' | 'success' | 'warning' };

export function FeedbackToast({ feedback, onClose }: { feedback: Feedback; onClose: () => void }) {
  return <aside role={feedback.kind === 'error' ? 'alert' : 'status'} className={`screen-only fixed top-4 right-4 left-4 z-50 rounded-2xl border bg-white p-5 shadow-xl sm:left-auto sm:w-96 ${feedback.kind === 'error' ? 'border-red-300' : feedback.kind === 'warning' ? 'border-amber-300' : 'border-line'}`}>
    <div className="flex items-start gap-3"><span className={`mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-full ${feedback.kind === 'error' ? 'bg-red-50 text-red-700' : feedback.kind === 'warning' ? 'bg-amber-50 text-amber-800' : 'bg-canvas text-ink'}`}><Icon name={feedback.kind === 'success' ? 'check' : 'warning'} /></span><div className="min-w-0 flex-1"><p className="font-semibold">{feedback.kind === 'error' ? ptBR.guest.alertError : feedback.kind === 'warning' ? ptBR.guest.alertWarning : ptBR.guest.alertSuccess}</p><p className="mt-2 text-sm leading-relaxed text-muted">{feedback.message}</p></div><button type="button" className="btn !px-3" aria-label={ptBR.guest.close} onClick={onClose}><Icon name="close" /></button></div>
  </aside>;
}
