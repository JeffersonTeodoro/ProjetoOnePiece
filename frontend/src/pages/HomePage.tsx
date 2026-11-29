import { useCallback, useEffect, useMemo, useState } from "react";
import { Anchor, ArrowDown, ArrowRight, Compass, MapPin, PackageCheck, Search, ShieldCheck, ShoppingBag } from "lucide-react";
import { Link, useSearchParams, useNavigate } from "react-router-dom";
import { api, formatCurrency, queryString } from "../api/client";
import type { ApiPage, Card, Listing, PublicStore } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { CardTile } from "../components/CardTile";
import { EmptyState, ErrorState, LoadingState } from "../components/Feedback";

export function HomePage() {
  const [params, setParams] = useSearchParams();
  const [cards, setCards] = useState<Card[]>([]);
  const [discoveryCards, setDiscoveryCards] = useState<Card[]>([]);
  const [listings, setListings] = useState<Listing[]>([]);
  const [stores, setStores] = useState<PublicStore[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [marketError, setMarketError] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [name, setName] = useState(params.get("name") ?? "");
  const [code, setCode] = useState("");
  const [character, setCharacter] = useState("");
  const [rarity, setRarity] = useState("");
  const [edition, setEdition] = useState("");
  const [minimumPrice, setMinimumPrice] = useState("");
  const [maximumPrice, setMaximumPrice] = useState("");
  const [condition, setCondition] = useState("");
  const [adding, setAdding] = useState("");
  const [notice, setNotice] = useState("");
  const [heroVideoEnabled, setHeroVideoEnabled] = useState(() => {
    if (typeof window === "undefined") return false;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const connection = (navigator as Navigator & { connection?: { saveData?: boolean } }).connection;
    return !reducedMotion && !connection?.saveData;
  });
  const [heroVideoFailed, setHeroVideoFailed] = useState(false);
  const { user } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
    const updateVideoPreference = () => {
      const connection = (navigator as Navigator & { connection?: { saveData?: boolean } }).connection;
      setHeroVideoEnabled(!motionPreference.matches && !connection?.saveData);
    };
    motionPreference.addEventListener("change", updateVideoPreference);
    return () => motionPreference.removeEventListener("change", updateVideoPreference);
  }, []);

  const loadCards = useCallback(async (requestedPage = 0) => {
    setLoading(true);
    setError("");
    try {
      const query = queryString({ name, code, character, rarity, edition, page: requestedPage, size: 12 });
      const response = await api.get<ApiPage<Card>>(`/cards?${query}`);
      setCards(response.content);
      setTotalPages(response.totalPages);
      setPage(response.number);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar o catálogo.");
    } finally {
      setLoading(false);
    }
  }, [name, code, character, rarity, edition]);

  useEffect(() => {
    setName(params.get("name") ?? "");
  }, [params]);

  useEffect(() => { void loadCards(); }, [loadCards]);

  useEffect(() => {
    let active = true;
    Promise.all([
      api.get<ApiPage<Card>>("/cards?page=0&size=60"),
      api.get<ApiPage<Listing>>("/listings?page=0&size=100"),
      api.get<ApiPage<PublicStore>>("/stores?page=0&size=8"),
    ]).then(([catalog, market, storePage]) => {
      if (!active) return;
      setDiscoveryCards(catalog.content);
      setListings(market.content);
      setStores(storePage.content);
    }).catch((reason: unknown) => {
      if (active) setMarketError(reason instanceof Error ? reason.message : "Não foi possível carregar dados do marketplace.");
    });
    return () => { active = false; };
  }, []);

  function submitSearch(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setParams(name.trim() ? { name: name.trim() } : {});
    void loadCards(0);
  }

  async function addToCart(listingId: string) {
    if (!user) {
      navigate("/login", { state: { from: { pathname: "/" } } });
      return;
    }
    setAdding(listingId);
    setNotice("");
    try {
      await api.post("/cart/items", { listingId, quantity: 1 });
      setNotice("Anúncio adicionado ao carrinho.");
    } catch (reason) {
      setNotice(reason instanceof Error ? reason.message : "Não foi possível adicionar ao carrinho.");
    } finally {
      setAdding("");
    }
  }

  const editions = useMemo(() => {
    const seen = new Set<string>();
    return discoveryCards.flatMap((card) => card.printings).filter((printing) => {
      if (!printing.editionCode || seen.has(printing.editionCode)) return false;
      seen.add(printing.editionCode);
      return true;
    }).slice(0, 6);
  }, [discoveryCards]);

  const rareCards = useMemo(() => discoveryCards.filter((card) => {
    const rarity = card.rarity.toUpperCase().replace(/\s+/g, " ").trim();
    return /^(R|SR|SEC|SP|TR|MANGA)(?:\b|-|$)/.test(rarity)
      || /\b(RARE|SUPER RARE|SECRET RARE|TREASURE RARE)\b/.test(rarity);
  }).slice(0, 4), [discoveryCards]);

  const filteredListings = useMemo(() => listings
    .filter((listing) => !condition || listing.condition === condition)
    .sort((first, second) => first.unitPrice - second.unitPrice)
    .slice(0, 12), [condition, listings]);

  return (
    <>
      <section className="hero">
        <img className="hero-media-fallback" src="/images/one-piece-hero.jpg" alt="" aria-hidden="true" />
        {heroVideoEnabled && !heroVideoFailed && (
          <video
            className="hero-video"
            autoPlay
            loop
            muted
            playsInline
            preload="none"
            poster="/images/one-piece-hero.jpg"
            onError={() => setHeroVideoFailed(true)}
            aria-hidden="true"
            tabIndex={-1}
          >
            <source src="/videos/grand-line-hero.mp4" type="video/mp4" />
          </video>
        )}
        <div className="hero-map-lines" aria-hidden="true" />
        <div className="hero-copy">
          <span className="eyebrow"><span className="eyebrow-dot" /> UM PORTO PARA COLECIONADORES</span>
          <h1>Trace sua rota<br /><em>até o tesouro.</em></h1>
          <p>Encontre cartas One Piece TCG, compare anúncios reais e cuide da sua coleção em um só lugar.</p>
          <a className="button button-primary hero-cta" href="#catalog">Explorar cartas <ArrowDown size={17} /></a>
          <div className="hero-proof"><span><ShieldCheck size={16} /> Lojas aprovadas</span><span><Anchor size={16} /> Marketplace especializado</span></div>
        </div>
        <div className="hero-index">LOGBOOK <span>01</span> · EAST BLUE</div>
      </section>

      <section className="trust-strip" aria-label="Sobre o marketplace">
        <div><span className="trust-number">01</span><strong>Feito para One Piece TCG</strong><span>Catálogo centralizado de cartas e impressões</span></div>
        <div><span className="trust-number">02</span><strong>Anúncios de vendedores</strong><span>Preço e disponibilidade informados por loja</span></div>
        <div><span className="trust-number">03</span><strong>Seu álbum pessoal</strong><span>Registre cartas e acompanhe valores de referência</span></div>
      </section>

      <section className="catalog-section" id="catalog">
        <div className="section-heading"><div><span className="eyebrow">CATÁLOGO CENTRAL</span><h2>Encontre sua próxima carta.</h2><p className="section-subtitle">Pesquise cartas e impressões cadastradas no catálogo da plataforma.</p></div><span className="catalog-count">{loading ? "Consultando..." : `${cards.length} nesta página`}</span></div>
        <form className="catalog-filters" onSubmit={submitSearch}>
          <label className="filter-search"><Search size={17} /><input placeholder="Nome da carta" value={name} onChange={(event) => setName(event.target.value)} /></label>
          <input aria-label="Código da carta" placeholder="Código" value={code} onChange={(event) => setCode(event.target.value)} />
          <input aria-label="Personagem" placeholder="Personagem" value={character} onChange={(event) => setCharacter(event.target.value)} />
          <input aria-label="Raridade" placeholder="Raridade" value={rarity} onChange={(event) => setRarity(event.target.value)} />
          <input aria-label="Edição" placeholder="Edição" value={edition} onChange={(event) => setEdition(event.target.value)} />
          <button className="button button-dark" type="submit">Buscar <ArrowRight size={16} /></button>
        </form>
        {error && <ErrorState message={error} onRetry={() => void loadCards(page)} />}
        {loading ? <LoadingState label="Consultando o catálogo..." /> : cards.length ? <>
          <div className="card-grid">{cards.map((card) => <CardTile key={card.id} card={card} />)}</div>
          {totalPages > 1 && <div className="pagination"><button className="button button-outline" disabled={page === 0} onClick={() => void loadCards(page - 1)}>Anterior</button><span>{page + 1} <i>/</i> {totalPages}</span><button className="button button-outline" disabled={page + 1 >= totalPages} onClick={() => void loadCards(page + 1)}>Próxima <ArrowRight size={15} /></button></div>}
        </> : !error ? <EmptyState title="Nenhuma carta encontrada." text="Ajuste os filtros e tente uma nova busca." /> : null}
      </section>

      {editions.length > 0 && <section className="discovery-section">
        <div className="section-heading"><div><span className="eyebrow">IMPRESSÕES DO CATÁLOGO</span><h2>Explore por expansão.</h2><p className="section-subtitle">Edições encontradas nos registros atuais do catálogo.</p></div></div>
        <div className="edition-grid">{editions.map((edition) => <button key={edition.id} className="edition-card" onClick={() => { setEdition(edition.editionCode); setParams({}); document.getElementById("catalog")?.scrollIntoView({ behavior: "smooth" }); }}><span className="edition-seal"><Compass size={21} /></span><strong>{edition.editionName || edition.editionCode}</strong><small>{edition.editionCode} · {edition.rarity}</small><ArrowRight size={16} /></button>)}</div>
      </section>}

      {rareCards.length > 0 && <section className="alternate-section"><div className="section-heading"><div><span className="eyebrow">RARIDADES DO CATÁLOGO</span><h2>Cartas raras em destaque.</h2><p className="section-subtitle">Classificadas a partir da raridade registrada em cada carta.</p></div></div><div className="card-grid">{rareCards.map((card) => <CardTile key={card.id} card={card} />)}</div></section>}

      <section className="market-section">
        <div className="section-heading"><div><span className="eyebrow">MERCADO AO VIVO</span><h2>Anúncios disponíveis.</h2><p className="section-subtitle">Preços e estoque publicados por vendedores; não são registros de vendas concluídas.</p></div><div className="market-controls"><label>Condição<select value={condition} onChange={(event) => setCondition(event.target.value)}><option value="">Todas</option>{["MINT", "NEAR_MINT", "EXCELLENT", "GOOD", "LIGHT_PLAYED", "PLAYED", "POOR"].map((item) => <option key={item}>{item}</option>)}</select></label><label>Preço mínimo<input aria-label="Preço mínimo" type="number" min="0" step="0.01" value={minimumPrice} onChange={(event) => setMinimumPrice(event.target.value)} /></label><label>Preço máximo<input aria-label="Preço máximo" type="number" min="0" step="0.01" value={maximumPrice} onChange={(event) => setMaximumPrice(event.target.value)} /></label><button className="button button-outline" onClick={async () => { try { const result = await api.get<ApiPage<Listing>>(`/listings?${queryString({ minimumPrice, maximumPrice, page: 0, size: 100 })}`); setListings(result.content); setMarketError(""); } catch (reason) { setMarketError(reason instanceof Error ? reason.message : "Não foi possível filtrar anúncios."); } }}>Filtrar</button></div></div>
        {notice && <p className="inline-notice" role="status">{notice}</p>}
        {marketError && <p className="form-error" role="alert">{marketError}</p>}
        {filteredListings.length ? <div className="market-grid">{filteredListings.map((listing) => <article className="market-card" key={listing.id}>
          <div className="market-card-art">{listing.imageUrls[0] ? <img src={listing.imageUrls[0]} alt={listing.cardName} loading="lazy" /> : <div><Anchor size={25} /><strong>{listing.cardCode}</strong></div>}<span>{listing.condition.replaceAll("_", " ")}</span></div>
          <div className="market-card-body"><span className="store-type">{listing.editionCode} · {listing.variant}</span><h3>{listing.cardName}</h3><p>{listing.cardCode} · {listing.collectorNumber}</p><p>{listing.language} · {listing.finish} · {listing.available} disponível(is)</p><div className="market-card-buy"><span><small>{listing.storeName}</small><strong>{formatCurrency(listing.unitPrice, listing.currency)}</strong></span><button aria-label={`Adicionar ${listing.cardName} ao carrinho`} className="icon-buy" disabled={adding === listing.id || listing.available < 1} onClick={() => void addToCart(listing.id)}>{adding === listing.id ? "…" : <ShoppingBag size={17} />}</button></div></div>
        </article>)}</div> : !marketError ? <p className="quiet-note">Não há anúncios que correspondam aos filtros disponíveis neste momento.</p> : null}
        <Link to="/stores" className="section-link">Conhecer lojas aprovadas <ArrowRight size={16} /></Link>
      </section>

      <section className="store-feature-section"><div className="section-heading"><div><span className="eyebrow">COMUNIDADE DE VENDEDORES</span><h2>Lojas aprovadas.</h2><p className="section-subtitle">Conheça os vendedores ativos na plataforma.</p></div><Link className="section-link" to="/stores">Ver todas <ArrowRight size={15} /></Link></div>
        {stores.length ? <div className="store-grid home-store-grid">{stores.slice(0, 4).map((store) => <Link className="store-card" key={store.id} to={`/stores/${store.slug}`}><span className="store-emblem"><Anchor size={19} /></span><span className="store-type">{store.sellerType === "BUSINESS" ? "LOJA" : "VENDEDOR INDIVIDUAL"}</span><h3>{store.name}</h3><p>{store.description || "Vendedor aprovado de One Piece TCG."}</p>{(store.city || store.state) && <span className="store-location"><MapPin size={14} />{[store.city, store.state].filter(Boolean).join(", ")}</span>}<span className="store-visit">Visitar loja <ArrowRight size={15} /></span></Link>)}</div> : <p className="quiet-note">{marketError || "As lojas aprovadas aparecerão aqui."}</p>}
      </section>

      {discoveryCards.some((card) => card.printings.some((printing) => printing.alternateArt)) && <section className="alternate-section"><div className="section-heading"><div><span className="eyebrow">VARIANTES REGISTRADAS</span><h2>Artes alternativas.</h2><p className="section-subtitle">Impressões identificadas como alternate art nos dados do catálogo.</p></div></div><div className="card-grid">{discoveryCards.filter((card) => card.printings.some((printing) => printing.alternateArt)).slice(0, 4).map((card) => <CardTile key={card.id} card={card} />)}</div></section>}

      <section className="bottom-callout"><div className="callout-icon"><PackageCheck size={23} /></div><div><span className="eyebrow">ÁLBUM DE COLECIONADOR</span><h2>Guarde sua rota e acompanhe seu acervo.</h2></div><Link className="button button-primary" to={user ? "/collection" : "/login"}>Minha coleção <ArrowRight size={17} /></Link></section>
    </>
  );
}
