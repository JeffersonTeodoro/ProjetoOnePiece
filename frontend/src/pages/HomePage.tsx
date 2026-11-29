import { useCallback, useEffect, useState } from "react";
import { ArrowDownRight, ArrowRight, Compass, Search, ShieldCheck, Sparkles } from "lucide-react";
import { useSearchParams } from "react-router-dom";
import { api, queryString } from "../api/client";
import type { ApiPage, Card } from "../api/types";
import { CardTile } from "../components/CardTile";
import { EmptyState, ErrorState, LoadingState } from "../components/Feedback";

export function HomePage() {
  const [params, setParams] = useSearchParams();
  const [cards, setCards] = useState<Card[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [name, setName] = useState(params.get("name") ?? "");
  const [code, setCode] = useState("");
  const [rarity, setRarity] = useState("");
  const [edition, setEdition] = useState("");

  const loadCards = useCallback(async (requestedPage = 0) => {
    setLoading(true);
    setError("");
    try {
      const query = queryString({ name, code, rarity, edition, page: requestedPage, size: 12 });
      const response = await api.get<ApiPage<Card>>(`/cards?${query}`);
      setCards(response.content);
      setTotalPages(response.totalPages);
      setPage(response.number);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar o catálogo.");
    } finally {
      setLoading(false);
    }
  }, [name, code, rarity, edition]);

  useEffect(() => {
    setName(params.get("name") ?? "");
  }, [params]);

  useEffect(() => {
    void loadCards();
  }, [loadCards]);

  function submitSearch(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setParams(name.trim() ? { name: name.trim() } : {});
    void loadCards(0);
  }

  return (
    <>
      <section className="hero">
        <div className="hero-grain" />
        <div className="hero-copy">
          <span className="eyebrow"><span className="eyebrow-dot" /> O MERCADO DEFINITIVO DE ONE PIECE TCG</span>
          <h1>Seu próximo<br /><em>grande tesouro.</em></h1>
          <p>Encontre cartas raras, complete sua coleção e negocie com quem vive o mesmo universo.</p>
          <a className="button button-primary hero-cta" href="#catalog">Explorar o catálogo <ArrowDownRight size={18} /></a>
          <div className="hero-proof"><span><ShieldCheck size={16} /> Vendedores verificados</span><span><Sparkles size={16} /> Só One Piece TCG</span></div>
        </div>
        <div className="hero-visual" aria-hidden="true">
          <div className="hero-sun" />
          <div className="hero-card hero-card-back"><span>OP</span><small>GRAND LINE</small></div>
          <div className="hero-card hero-card-front"><span className="hero-card-symbol">☠</span><span>THE<br />COLLECTION</span><small>ONE PIECE CARD GAME</small></div>
          <div className="hero-stamp">SET<br />SAIL</div>
          <div className="hero-caption">COLECIONE<br />SEM LIMITES</div>
        </div>
        <div className="hero-index">01 <span>/</span> GRAND LINE</div>
      </section>

      <section className="trust-strip" aria-label="Benefícios">
        <div><span className="trust-number">01</span><strong>Mercado especializado</strong><span>Exclusivo de One Piece TCG</span></div>
        <div><span className="trust-number">02</span><strong>Mais perto do tesouro</strong><span>Encontre a versão certa</span></div>
        <div><span className="trust-number">03</span><strong>Compra com confiança</strong><span>Anúncios de lojas aprovadas</span></div>
      </section>

      <section className="catalog-section" id="catalog">
        <div className="section-heading">
          <div><span className="eyebrow">O CATÁLOGO</span><h2>Encontre sua próxima carta.</h2></div>
          <span className="catalog-count">{loading ? "..." : `${cards.length} cartas nesta página`}</span>
        </div>
        <form className="catalog-filters" onSubmit={submitSearch}>
          <label className="filter-search"><Search size={17} /><input placeholder="Nome da carta ou personagem" value={name} onChange={(event) => setName(event.target.value)} /></label>
          <input aria-label="Código da carta" placeholder="Código (ex.: OP01-001)" value={code} onChange={(event) => setCode(event.target.value)} />
          <input aria-label="Raridade" placeholder="Raridade" value={rarity} onChange={(event) => setRarity(event.target.value)} />
          <input aria-label="Edição" placeholder="Edição" value={edition} onChange={(event) => setEdition(event.target.value)} />
          <button className="button button-dark" type="submit">Buscar <ArrowRight size={16} /></button>
        </form>
        {error && <ErrorState message={error} onRetry={() => void loadCards(page)} />}
        {loading ? <LoadingState label="Consultando o catálogo..." /> : cards.length ? (
          <>
            <div className="card-grid">{cards.map((card) => <CardTile key={card.id} card={card} />)}</div>
            {totalPages > 1 && <div className="pagination">
              <button className="button button-outline" disabled={page === 0} onClick={() => void loadCards(page - 1)}>Anterior</button>
              <span>{page + 1} <i>/</i> {totalPages}</span>
              <button className="button button-outline" disabled={page + 1 >= totalPages} onClick={() => void loadCards(page + 1)}>Próxima <ArrowRight size={15} /></button>
            </div>}
          </>
        ) : !error ? <EmptyState title="Nenhuma carta encontrada." text="Ajuste os filtros e tente uma nova busca." /> : null}
      </section>

      <section className="bottom-callout">
        <div className="callout-icon"><Compass size={23} /></div>
        <div><span className="eyebrow">A GRANDE VIAGEM COMEÇA AQUI</span><h2>Uma coleção. Infinitas histórias.</h2></div>
        <a className="button button-primary" href="#catalog">Encontrar cartas <ArrowRight size={17} /></a>
      </section>
    </>
  );
}
