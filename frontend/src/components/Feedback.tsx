import { AlertCircle, RefreshCw } from "lucide-react";

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="feedback error-feedback" role="alert">
      <AlertCircle size={19} />
      <span>{message}</span>
      {onRetry && <button className="icon-button" onClick={onRetry} aria-label="Tentar novamente"><RefreshCw size={17} /></button>}
    </div>
  );
}

export function LoadingState({ label = "Carregando..." }: { label?: string }) {
  return <div className="page-loading"><span className="spinner" />{label}</div>;
}

export function EmptyState({ title, text }: { title: string; text: string }) {
  return <div className="empty-state"><span className="eyebrow">MAR CALMO POR AQUI</span><h2>{title}</h2><p>{text}</p></div>;
}
