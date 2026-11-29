import { useEffect, useState } from "react";
import { Anchor, ArrowRight, Eye, EyeOff, ShieldCheck } from "lucide-react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ApiError } from "../api/client";
import { useAuth } from "../auth/AuthContext";

export function LoginPage() {
  const { user, signIn, signUp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const sessionExpired = (location.state as { sessionExpired?: boolean } | null)?.sessionExpired ?? false;
  const [videoEnabled, setVideoEnabled] = useState(() => (
    typeof window !== "undefined" &&
    !window.matchMedia("(prefers-reduced-motion: reduce)").matches
  ));
  const [videoFailed, setVideoFailed] = useState(false);
  const [mode, setMode] = useState<"login" | "register">("login");
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [values, setValues] = useState({
    email: "",
    password: "",
    firstName: "",
    lastName: "",
  });

  useEffect(() => {
    const preference = window.matchMedia("(prefers-reduced-motion: reduce)");
    const updatePreference = () => setVideoEnabled(!preference.matches);
    preference.addEventListener("change", updatePreference);
    return () => preference.removeEventListener("change", updatePreference);
  }, []);

  if (user) return <main className="auth-page"><div className="auth-card"><h1>Você já está conectado.</h1><button className="button button-primary" onClick={() => navigate("/")}>Ir para o catálogo <ArrowRight size={16} /></button></div></main>;

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      if (mode === "login") {
        await signIn(values.email, values.password);
      } else {
        await signUp(values);
      }
      const destination = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname ?? "/";
      navigate(destination, { replace: true });
    } catch (reason) {
      setError(reason instanceof ApiError ? reason.message : "Não foi possível autenticar. Tente novamente.");
    } finally {
      setBusy(false);
    }
  }

  function update(field: keyof typeof values, value: string) {
    setValues((current) => ({ ...current, [field]: value }));
  }

  return (
    <main className="auth-page">
      <aside className="auth-art">
        {videoEnabled && !videoFailed && (
          <video
            className="auth-art-video"
            autoPlay
            loop
            muted
            playsInline
            preload="none"
            poster="/images/one-piece-hero.jpg"
            onError={() => setVideoFailed(true)}
            aria-hidden="true"
            tabIndex={-1}
          >
            <source src="/videos/login-hero.mp4" type="video/mp4" />
          </video>
        )}
        <div className="auth-video-shade" aria-hidden="true" />
        <div className="auth-art-sun" />
        <div className="auth-art-voyage" aria-hidden="true">
          <span className="auth-art-mast" />
          <span className="auth-art-sail auth-art-sail-large" />
          <span className="auth-art-sail auth-art-sail-small" />
          <span className="auth-art-hull" />
          <span className="auth-art-wave auth-art-wave-one" />
          <span className="auth-art-wave auth-art-wave-two" />
        </div>
        <span className="auth-art-kicker"><Anchor size={17} /> NAVEGUE COM A GENTE</span>
        <h2>O tesouro<br />está mais<br /><em>perto.</em></h2>
        <p>Entre para encontrar cartas, cuidar da coleção e acompanhar seus pedidos.</p>
        <div className="auth-art-mark">OP<br /><small>TCG</small></div>
      </aside>
      <section className="auth-form-wrap">
        <div className="auth-card">
          <span className="eyebrow">BEM-VINDO À GRAND LINE</span>
          <h1>{mode === "login" ? "Acesse sua conta." : "Crie sua conta."}</h1>
          <p className="auth-subtitle">{mode === "login" ? "Entre e continue sua jornada." : "Sua próxima descoberta começa aqui."}</p>
          {sessionExpired && <p className="inline-notice" role="status">Sua sessão expirou. Entre novamente para continuar.</p>}
          <div className="auth-tabs">
            <button className={mode === "login" ? "active" : ""} onClick={() => { setMode("login"); setError(""); }}>Entrar</button>
            <button className={mode === "register" ? "active" : ""} onClick={() => { setMode("register"); setError(""); }}>Criar conta</button>
          </div>
          <form onSubmit={submit} className="form-stack">
            {mode === "register" && <div className="input-row">
              <label>Nome<input required maxLength={100} autoComplete="given-name" value={values.firstName} onChange={(event) => update("firstName", event.target.value)} /></label>
              <label>Sobrenome<input required maxLength={100} autoComplete="family-name" value={values.lastName} onChange={(event) => update("lastName", event.target.value)} /></label>
            </div>}
            <label>E-mail<input required type="email" autoComplete="email" value={values.email} onChange={(event) => update("email", event.target.value)} /></label>
            <label>Senha
              <span className="password-field">
                <input required type={showPassword ? "text" : "password"} minLength={mode === "register" ? 12 : 1} maxLength={72} autoComplete={mode === "login" ? "current-password" : "new-password"} value={values.password} onChange={(event) => update("password", event.target.value)} />
                <button type="button" className="password-toggle" onClick={() => setShowPassword((show) => !show)} aria-label={showPassword ? "Ocultar senha" : "Mostrar senha"}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button>
              </span>
              {mode === "register" && <small className="field-note">Use pelo menos 12 caracteres.</small>}
            </label>
            {error && <div className="form-error" role="alert">{error}</div>}
            <button className="button button-primary button-wide" disabled={busy}>
              {busy ? "Aguarde..." : mode === "login" ? "Entrar na conta" : "Criar minha conta"} {!busy && <ArrowRight size={17} />}
            </button>
          </form>
          <p className="secure-note"><ShieldCheck size={15} /> Seus dados são protegidos e usados somente na plataforma.</p>
          <div className="auth-switch">
            {mode === "login" ? <>Ainda não tem conta? <button onClick={() => setMode("register")}>Cadastre-se</button></> : <>Já tem uma conta? <button onClick={() => setMode("login")}>Entrar</button></>}
          </div>
          <Link to="/" className="back-home">Voltar ao catálogo</Link>
        </div>
      </section>
    </main>
  );
}
