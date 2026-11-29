import { useEffect, useState } from "react";
import { Anchor, ArrowRight, MapPin, Store as StoreIcon } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api, formatCurrency, queryString } from "../api/client";
import type { ApiPage, Listing, PublicStore, StoreReview } from "../api/types";
import { ErrorState, LoadingState } from "../components/Feedback";
import { useAuth } from "../auth/AuthContext";

export function StoresPage() {
  const [stores, setStores] = useState<PublicStore[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get<ApiPage<PublicStore>>("/stores?page=0&size=40")
      .then((response) => setStores(response.content))
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Não foi possível carregar as lojas."))
      .finally(() => setLoading(false));
  }, []);

  return (
    <section className="content-page">
      <header className="page-title"><div><span className="eyebrow">PORTOS DA GRAND LINE</span><h1>Lojas aprovadas</h1><p className="page-lead">Conheça os vendedores ativos e explore seus anúncios publicados.</p></div><StoreIcon className="title-icon" size={32} /></header>
      {error && <ErrorState message={error} onRetry={() => window.location.reload()} />}
      {loading ? <LoadingState label="Localizando lojas..." /> : stores.length ? (
        <div className="store-grid">{stores.map((store) => <Link className="store-card" key={store.id} to={`/stores/${store.slug}`}>
          <span className="store-emblem"><Anchor size={21} /></span><span className="store-type">{store.sellerType === "BUSINESS" ? "LOJA" : "VENDEDOR INDIVIDUAL"}</span><h2>{store.name}</h2>
          <p>{store.description || "Vendedor aprovado no marketplace One Piece TCG."}</p>
          {(store.city || store.state) && <span className="store-location"><MapPin size={14} /> {[store.city, store.state].filter(Boolean).join(", ")}</span>}
          <span className="store-visit">Visitar loja <ArrowRight size={15} /></span>
        </Link>)}</div>
      ) : !error ? <div className="empty-state"><span className="eyebrow">AINDA SEM LOJAS</span><h2>Este porto está à espera dos primeiros vendedores.</h2><p>As lojas aprovadas aparecerão aqui.</p></div> : null}
    </section>
  );
}

export function StorePage() {
  const { slug = "" } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [store, setStore] = useState<PublicStore | null>(null);
  const [listings, setListings] = useState<Listing[]>([]);
  const [reviews, setReviews] = useState<StoreReview[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [adding, setAdding] = useState("");

  useEffect(() => {
    let active = true;
    setLoading(true);
    api.get<PublicStore>(`/stores/${encodeURIComponent(slug)}`).then(async (storeResult) => {
      const [listingResult, reviewResult] = await Promise.all([
        api.get<ApiPage<Listing>>("/listings?" + queryString({ storeId: storeResult.id, page: 0, size: 40 })),
        api.get<ApiPage<StoreReview>>(`/stores/${encodeURIComponent(slug)}/reviews?page=0&size=20`),
      ]);
      if (!active) return;
      setStore(storeResult);
      setListings(listingResult.content);
      setReviews(reviewResult.content);
    }).catch((reason: unknown) => {
      if (active) setError(reason instanceof Error ? reason.message : "Não foi possível carregar esta loja.");
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [slug]);

  if (loading) return <section className="content-page"><LoadingState label="Abrindo o porto..." /></section>;
  if (error || !store) return <section className="content-page"><ErrorState message={error || "Loja não encontrada."} onRetry={() => window.location.reload()} /></section>;
  const storeListings = listings;
  const average = reviews.length ? reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length : null;
  async function addToCart(listingId: string) {
    if (!user) {
      navigate("/login", { state: { from: { pathname: `/stores/${slug}` } } });
      return;
    }
    setAdding(listingId);
    setNotice("");
    try {
      await api.post("/cart/items", { listingId, quantity: 1 });
      setNotice("Anúncio adicionado ao carrinho.");
    } catch (reason) {
      setNotice(reason instanceof Error ? reason.message : "Não foi possível adicionar ao carrinho.");
    } finally { setAdding(""); }
  }
  return (
    <section className="content-page">
      <Link to="/stores" className="back-link"><ArrowRight className="back-arrow" size={15} /> Todas as lojas</Link>
      <div className="store-profile"><span className="store-emblem"><Anchor size={25} /></span><div><span className="eyebrow">{store.sellerType === "BUSINESS" ? "LOJA APROVADA" : "VENDEDOR INDIVIDUAL"}</span><h1>{store.name}</h1><p>{store.description || "Vendedor One Piece TCG aprovado no marketplace."}</p></div><div className="store-rating">{average === null ? "Sem avaliações públicas" : <><strong>{average.toFixed(1)} / 5</strong><span>{reviews.length} avaliações nesta página</span></>}</div></div>
      <section className="store-section"><div className="section-heading"><div><span className="eyebrow">ANÚNCIOS PUBLICADOS</span><h2>À venda neste porto</h2></div><span className="catalog-count">{storeListings.length} anúncios carregados</span></div>
        {notice && <p className="inline-notice" role="status">{notice}</p>}
        {storeListings.length ? <div className="market-list">{storeListings.map((listing) => <article className="market-row" key={listing.id}>
          <div className="market-art">{listing.imageUrls[0] ? <img src={listing.imageUrls[0]} alt={listing.cardName} loading="lazy" /> : <span>{listing.cardCode}</span>}</div><div className="market-info"><span className="store-type">{listing.editionCode} · {listing.condition.replaceAll("_", " ")}</span><h3>{listing.cardName}</h3><p>{listing.cardCode} · {listing.collectorNumber} · {listing.language} · {listing.variant}</p><small>{listing.available} disponível(is)</small></div><div className="market-purchase"><strong className="market-price">{formatCurrency(listing.unitPrice, listing.currency)}</strong><button className="button button-outline" disabled={adding === listing.id || listing.available < 1} onClick={() => void addToCart(listing.id)}>{adding === listing.id ? "Adicionando..." : "Adicionar ao carrinho"}</button></div>
        </article>)}</div> : <p className="quiet-note">A loja não tem anúncios ativos nesta página do catálogo.</p>}
      </section>
      <section className="store-section"><div className="section-heading"><div><span className="eyebrow">COMUNIDADE</span><h2>Avaliações</h2></div></div>
        {reviews.length ? <div className="review-grid">{reviews.map((review) => <article className="review-card" key={review.id}><div className="review-stars" aria-label={`${review.rating} de 5 estrelas`}>{"★".repeat(review.rating)}{"☆".repeat(5 - review.rating)}</div><p>{review.comment || "Avaliação sem comentário."}</p><time>{new Date(review.createdAt).toLocaleDateString("pt-BR")}</time></article>)}</div> : <p className="quiet-note">Esta loja ainda não tem avaliações públicas.</p>}
      </section>
    </section>
  );
}
