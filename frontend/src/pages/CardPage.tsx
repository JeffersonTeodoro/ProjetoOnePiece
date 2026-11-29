import { useEffect, useState } from "react";
import { ArrowLeft, ArrowRight, Check, Clock3, PackageCheck, ShoppingBag, Sparkles } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api, formatCurrency, queryString } from "../api/client";
import type { ApiPage, Card, Listing } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { ErrorState, LoadingState } from "../components/Feedback";

export function CardPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [card, setCard] = useState<Card | null>(null);
  const [selectedPrintingId, setSelectedPrintingId] = useState("");
  const [listings, setListings] = useState<Listing[]>([]);
  const [loading, setLoading] = useState(true);
  const [listingsLoading, setListingsLoading] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [adding, setAdding] = useState("");

  useEffect(() => {
    let active = true;
    if (!id) return;
    setLoading(true);
    api.get<Card>(`/cards/${id}`)
      .then((response) => {
        if (!active) return;
        setCard(response);
        const firstPrinting = response.printings[0]?.id ?? "";
        setSelectedPrintingId(firstPrinting);
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : "Não foi possível carregar esta carta.");
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  useEffect(() => {
    let active = true;
    if (!selectedPrintingId) return;
    setListingsLoading(true);
    const query = queryString({ printingId: selectedPrintingId, page: 0, size: 50 });
    api.get<ApiPage<Listing>>(`/listings?${query}`)
      .then((response) => { if (active) setListings(response.content); })
      .catch((reason: unknown) => {
        if (active) setNotice(reason instanceof Error ? reason.message : "Anúncios indisponíveis no momento.");
      })
      .finally(() => { if (active) setListingsLoading(false); });
    return () => { active = false; };
  }, [selectedPrintingId]);

  async function addToCart(listingId: string) {
    if (!user) {
      navigate("/login", { state: { from: { pathname: `/cards/${id}` } } });
      return;
    }
    setAdding(listingId);
    setNotice("");
    try {
      await api.post("/cart/items", { listingId, quantity: 1 });
      setNotice("Carta adicionada ao carrinho.");
    } catch (reason) {
      setNotice(reason instanceof Error ? reason.message : "Não foi possível adicionar ao carrinho.");
    } finally {
      setAdding("");
    }
  }

  if (loading) return <LoadingState label="Abrindo detalhes da carta..." />;
  if (error || !card) return <section className="content-page"><ErrorState message={error || "Carta não encontrada."} /><Link className="back-link" to="/"><ArrowLeft size={16} /> Voltar ao catálogo</Link></section>;

  const printing = card.printings.find((item) => item.id === selectedPrintingId) ?? card.printings[0];
  return (
    <section className="content-page">
      <Link className="back-link" to="/"><ArrowLeft size={16} /> Voltar ao catálogo</Link>
      <div className="detail-layout">
        <div className="detail-art">
          {printing?.imageUrl ? <img src={printing.imageUrl} alt={card.name} /> : <div className="detail-art-placeholder"><Sparkles size={42} /><span>{card.cardCode}</span><small>IMAGEM NÃO DISPONÍVEL</small></div>}
          {printing?.alternateArt && <span className="art-badge">ALT ART</span>}
        </div>
        <div className="detail-copy">
          <span className="eyebrow">{card.cardCode} <span>·</span> {card.rarity || "ONE PIECE TCG"}</span>
          <h1>{card.name}</h1>
          {card.nameAlt && <p className="alternate-name">{card.nameAlt}</p>}
          <div className="detail-facts">
            {card.characterName && <span><Sparkles size={15} /> Personagem: {card.characterName}</span>}
            {card.cardType && <span><PackageCheck size={15} /> Tipo: {card.cardType}</span>}
            {card.artist && <span>Ilustração: {card.artist}</span>}
          </div>
          {card.printings.length > 1 && <label className="printing-select">Impressão
            <select value={selectedPrintingId} onChange={(event) => setSelectedPrintingId(event.target.value)}>
              {card.printings.map((item) => <option key={item.id} value={item.id}>{item.editionCode} · {item.collectorNumber} · {item.variant || item.rarity}</option>)}
            </select>
          </label>}
          {printing && <div className="printing-specs">
            <div><small>EDIÇÃO</small><strong>{printing.editionName || printing.editionCode}</strong></div>
            <div><small>NÚMERO</small><strong>{printing.collectorNumber}</strong></div>
            <div><small>VARIANTE</small><strong>{printing.variant || (printing.alternateArt ? "Alternate Art" : "Standard")}</strong></div>
            <div><small>ACABAMENTO</small><strong>{printing.finish || "—"}</strong></div>
          </div>}
          <div className="seller-listing-heading"><div><span className="eyebrow">NO MARKETPLACE</span><h2>Anúncios disponíveis</h2></div><span className="listing-count">{listings.length} {listings.length === 1 ? "anúncio" : "anúncios"}</span></div>
          {notice && <div className="inline-notice" role="status"><Check size={16} /> {notice}</div>}
          {listingsLoading ? <LoadingState label="Buscando anúncios..." /> : listings.length ? <div className="seller-listings">
            {listings.map((listing) => (
              <article className="seller-listing" key={listing.id}>
                <div className="seller-listing-main">
                  <strong>{listing.storeName}</strong>
                  <span>{listing.condition} · {listing.language} · {listing.finish}</span>
                  {listing.description && <small>{listing.description}</small>}
                  <span className="stock-status"><PackageCheck size={14} /> {listing.available} disponível{listing.available === 1 ? "" : "is"}</span>
                </div>
                <div className="seller-listing-buy"><strong>{formatCurrency(listing.unitPrice, listing.currency)}</strong><button className="button button-dark" disabled={adding === listing.id || listing.available < 1} onClick={() => void addToCart(listing.id)}>{adding === listing.id ? "Adicionando..." : <><ShoppingBag size={15} /> Adicionar</>}</button></div>
              </article>
            ))}
          </div> : <div className="no-listings"><Clock3 size={19} /><span>Não há anúncios desta impressão no momento. Volte em breve.</span></div>}
          <Link className="text-link" to="/cart">Ver carrinho <ArrowRight size={15} /></Link>
        </div>
      </div>
    </section>
  );
}
