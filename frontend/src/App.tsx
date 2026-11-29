import { useEffect, useState } from "react";
import { Link, Navigate, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import {
  Anchor,
  ArrowRight,
  LogOut,
  Menu,
  Moon,
  Newspaper,
  Search,
  ShoppingBag,
  Sun,
  UserRound,
  X,
} from "lucide-react";
import { useAuth } from "./auth/AuthContext";
import { CartPage } from "./pages/CartPage";
import { CardPage } from "./pages/CardPage";
import { HomePage } from "./pages/HomePage";
import { LoginPage } from "./pages/LoginPage";
import { OrdersPage, OrderPage } from "./pages/OrdersPage";
import { SellerPage } from "./pages/SellerPage";
import { CollectionPage } from "./pages/CollectionPage";
import { StoresPage, StorePage } from "./pages/StoresPage";
import { NewsPage } from "./pages/NewsPage";

function Header() {
  const { user, signOut } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const [search, setSearch] = useState("");
  const navigate = useNavigate();
  const [theme, setTheme] = useState<"dark" | "light">(() => (
    localStorage.getItem("opm.theme") === "light" ? "light" : "dark"
  ));

  function toggleTheme() {
    setTheme((current) => {
      const next = current === "dark" ? "light" : "dark";
      localStorage.setItem("opm.theme", next);
      document.documentElement.dataset.theme = next;
      return next;
    });
  }

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
  }, [theme]);

  function submitSearch(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    navigate(`/?name=${encodeURIComponent(search.trim())}`);
    setMenuOpen(false);
  }

  return (
    <header className="site-header">
      <div className="header-inner">
        <Link className="brand" to="/" aria-label="Grand Line Market, início">
          <span className="brand-mark"><Anchor size={21} strokeWidth={2.2} /></span>
          <span className="brand-copy"><strong>GRAND LINE</strong><small>ONE PIECE CARD MARKET</small></span>
        </Link>
        <form className="header-search" onSubmit={submitSearch}>
          <Search size={17} />
          <input
            aria-label="Pesquisar cartas"
            placeholder="Busque por carta, personagem ou código..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
          <kbd>ENTER</kbd>
        </form>
        <nav className={`header-nav ${menuOpen ? "is-open" : ""}`}>
          <Link to="/" onClick={() => setMenuOpen(false)}>INÍCIO</Link>
          <Link to="/stores" onClick={() => setMenuOpen(false)}>LOJAS</Link>
          <Link to="/?name=" onClick={() => setMenuOpen(false)}>CATÁLOGO</Link>
          <Link to="/news" onClick={() => setMenuOpen(false)}><Newspaper size={15} /> NOVIDADES</Link>
          {user && <Link to="/collection" onClick={() => setMenuOpen(false)}>COLEÇÃO</Link>}
          {user && <Link to="/seller" onClick={() => setMenuOpen(false)}>VENDER</Link>}
          <Link to="/orders" onClick={() => setMenuOpen(false)}>PEDIDOS</Link>
          <button className="theme-toggle" type="button" onClick={toggleTheme} aria-label={theme === "dark" ? "Ativar modo claro" : "Ativar modo escuro"}>
            {theme === "dark" ? <Sun size={16} /> : <Moon size={16} />}
          </button>
          {user ? (
            <button className="nav-action" onClick={() => void signOut()} title="Sair">
              <LogOut size={17} /><span>Sair</span>
            </button>
          ) : (
            <Link to="/login" onClick={() => setMenuOpen(false)}><UserRound size={17} /> Entrar</Link>
          )}
          <Link className="cart-link" to="/cart" aria-label="Carrinho">
            <ShoppingBag size={18} /><span className="cart-label">Carrinho</span>
          </Link>
        </nav>
        <button className="mobile-menu" onClick={() => setMenuOpen((open) => !open)} aria-label={menuOpen ? "Fechar menu" : "Abrir menu"} aria-expanded={menuOpen}>
          {menuOpen ? <X size={21} /> : <Menu size={21} />}
        </button>
      </div>
    </header>
  );
}

function Footer() {
  return (
    <footer className="site-footer">
      <div className="footer-inner">
        <div className="brand footer-brand">
          <span className="brand-mark"><Anchor size={19} /></span>
          <span className="brand-copy"><strong>GRAND LINE</strong><small>ONE PIECE CARD MARKET</small></span>
        </div>
        <p>O próximo tesouro da sua coleção está por aqui.</p>
        <span>© {new Date().getFullYear()} Grand Line Market</span>
      </div>
    </footer>
  );
}

function RequireAuth({ children }: { children: React.ReactNode }) {
  const { user, loading, sessionExpired } = useAuth();
  const location = useLocation();
  if (loading) return <div className="page-loading"><span className="spinner" /> Preparando sua jornada...</div>;
  if (!user) return <Navigate to="/login" state={{ from: location, sessionExpired }} replace />;
  return children;
}

export function App() {
  const { loading } = useAuth();
  const navigate = useNavigate();
  if (loading) {
    return <div className="boot-screen"><span className="brand-mark"><Anchor size={24} /></span><span className="spinner" /></div>;
  }
  return (
    <>
      <Header />
      <main className="main-content">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/cards/:id" element={<CardPage />} />
          <Route path="/stores" element={<StoresPage />} />
          <Route path="/stores/:slug" element={<StorePage />} />
          <Route path="/news" element={<NewsPage />} />
          <Route path="/collection" element={<RequireAuth><CollectionPage /></RequireAuth>} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/cart" element={<RequireAuth><CartPage /></RequireAuth>} />
          <Route path="/seller" element={<RequireAuth><SellerPage /></RequireAuth>} />
          <Route path="/orders" element={<RequireAuth><OrdersPage /></RequireAuth>} />
          <Route path="/orders/:id" element={<RequireAuth><OrderPage /></RequireAuth>} />
          <Route path="*" element={<section className="empty-state"><span className="eyebrow">404 · ROTA NÃO ENCONTRADA</span><h1>Essa ilha ainda não foi mapeada.</h1><button className="button button-primary" onClick={() => navigate("/")}>Voltar ao início <ArrowRight size={17} /></button></section>} />
        </Routes>
      </main>
      <Footer />
    </>
  );
}
