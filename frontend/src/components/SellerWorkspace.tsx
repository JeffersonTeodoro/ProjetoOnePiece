import { useEffect, useMemo, useState } from "react";
import { Archive, ArrowRight, BadgeCheck, ClipboardList, PackageCheck, Plus, Store as StoreIcon, Trash2 } from "lucide-react";
import { api, formatCurrency, queryString } from "../api/client";
import type { ApiPage, Card, Listing, PublicStore, SellerOrder, StoreReview } from "../api/types";
import { ErrorState, LoadingState } from "./Feedback";

type Props = { store: PublicStore; onMessage: (message: string) => void };
type Shipment = { id: string; sellerOrderId: string; status: string; provider: string; carrier: string | null; trackingCode: string | null };
type ListingForm = { title: string; description: string; condition: string; language: string; variant: string; finish: string; unitPrice: string; quantity: string; imageUrls: string };
const emptyListing: ListingForm = { title: "", description: "", condition: "NEAR_MINT", language: "", variant: "STANDARD", finish: "STANDARD", unitPrice: "", quantity: "1", imageUrls: "" };

export function SellerWorkspace({ store, onMessage }: Props) {
  const [tab, setTab] = useState<"listings" | "orders" | "reviews">("listings");
  const [listings, setListings] = useState<Listing[]>([]);
  const [orders, setOrders] = useState<SellerOrder[]>([]);
  const [reviews, setReviews] = useState<StoreReview[]>([]);
  const [shipments, setShipments] = useState<Record<string, Shipment>>({});
  const [listingSearch, setListingSearch] = useState("");
  const [cards, setCards] = useState<Card[]>([]);
  const [selectedCard, setSelectedCard] = useState<Card | null>(null);
  const [printingId, setPrintingId] = useState("");
  const [listingForm, setListingForm] = useState<ListingForm>(emptyListing);
  const [editing, setEditing] = useState<Listing | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [loadingListings, setLoadingListings] = useState(true);
  const [loadingOrders, setLoadingOrders] = useState(true);
  const [loadingReviews, setLoadingReviews] = useState(true);

  async function loadListings() {
    setLoadingListings(true);
    try {
      const result = await api.get<ApiPage<Listing>>(`/listings/seller?${queryString({ storeId: store.id, page: 0, size: 100 })}`);
      setListings(result.content);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar os anúncios da loja.");
    } finally { setLoadingListings(false); }
  }

  useEffect(() => {
    let active = true;
    setLoadingOrders(true);
    api.get<ApiPage<SellerOrder>>("/seller/orders?page=0&size=100")
      .then((result) => { if (active) setOrders(result.content.filter((order) => order.storeId === store.id)); })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Não foi possível carregar os pedidos da loja."); })
      .finally(() => { if (active) setLoadingOrders(false); });
    setLoadingReviews(true);
    api.get<ApiPage<StoreReview>>(`/stores/${encodeURIComponent(store.slug)}/reviews?page=0&size=20`)
      .then((result) => { if (active) setReviews(result.content); })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Não foi possível carregar as avaliações."); })
      .finally(() => { if (active) setLoadingReviews(false); });
    return () => { active = false; };
  }, [store.id, store.slug]);

  useEffect(() => { void loadListings(); }, [store.id]);

  const activeCount = listings.filter((listing) => listing.status === "ACTIVE").length;
  const stockCount = listings.reduce((sum, listing) => sum + listing.available, 0);
  const orderTotal = useMemo(() => orders.reduce((sum, order) => sum + order.itemsSubtotal, 0), [orders]);

  async function searchCatalog(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const isCode = /^[A-Z]{1,5}\d{1,4}-?\d+/i.test(listingSearch.trim());
    try {
      const result = await api.get<ApiPage<Card>>(`/cards?${queryString({ name: isCode ? undefined : listingSearch, code: isCode ? listingSearch : undefined, page: 0, size: 20 })}`);
      setCards(result.content);
      setSelectedCard(null);
      setPrintingId("");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível pesquisar o catálogo.");
    }
  }

  function chooseCard(card: Card) {
    const printing = card.printings[0];
    setSelectedCard(card);
    setPrintingId(printing?.id ?? "");
    setListingForm({ ...emptyListing, title: card.name, variant: printing?.variant || "STANDARD", finish: printing?.finish || "STANDARD", language: printing?.language || "" });
  }

  function startEdit(listing: Listing) {
    setEditing(listing);
    setSelectedCard(null);
    setListingForm({
      title: listing.title, description: listing.description || "", condition: listing.condition,
      language: listing.language, variant: listing.variant, finish: listing.finish,
      unitPrice: String(listing.unitPrice), quantity: String(listing.available),
      imageUrls: listing.imageUrls.join("\n"),
    });
  }

  async function saveListing(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!editing && (!selectedCard || !printingId)) return;
    const body = {
      ...(editing ? {} : { storeId: store.id, printingId }),
      title: listingForm.title,
      description: listingForm.description || null,
      condition: listingForm.condition,
      language: listingForm.language,
      variant: listingForm.variant,
      finish: listingForm.finish,
      unitPrice: Number(listingForm.unitPrice),
      quantity: Number(listingForm.quantity),
      imageUrls: listingForm.imageUrls.split("\n").map((url) => url.trim()).filter(Boolean),
    };
    setBusy(true);
    setError("");
    try {
      if (editing) await api.put(`/listings/${editing.id}`, body);
      else await api.post("/listings", body);
      onMessage(editing ? "Anúncio atualizado." : "Anúncio criado como rascunho.");
      setEditing(null);
      setSelectedCard(null);
      setCards([]);
      setListingForm(emptyListing);
      await loadListings();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível salvar o anúncio.");
    } finally { setBusy(false); }
  }

  async function changeStatus(listing: Listing, status: string) {
    setBusy(true);
    setError("");
    try {
      await api.patch(`/listings/${listing.id}/status`, { status });
      onMessage(`Status do anúncio alterado para ${status}.`);
      await loadListings();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível alterar o anúncio.");
    } finally { setBusy(false); }
  }

  async function removeListing(listing: Listing) {
    if (!window.confirm(`Remover o anúncio “${listing.title}”?`)) return;
    setBusy(true);
    setError("");
    try {
      await api.delete(`/listings/${listing.id}`);
      onMessage("Anúncio removido.");
      await loadListings();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível remover o anúncio.");
    } finally { setBusy(false); }
  }

  async function createShipment(order: SellerOrder) {
    setBusy(true);
    setError("");
    try {
      const shipment = await api.post<Shipment>(`/seller/orders/${order.id}/shipment`);
      setShipments((current) => ({ ...current, [order.id]: shipment }));
      onMessage("Solicitação de etiqueta de envio realizada.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível solicitar a etiqueta. Verifique a integração de envio.");
    } finally { setBusy(false); }
  }

  const tabs = [
    { key: "listings" as const, label: "Anúncios e estoque", icon: <Archive size={16} /> },
    { key: "orders" as const, label: "Pedidos e envios", icon: <ClipboardList size={16} /> },
    { key: "reviews" as const, label: "Avaliações", icon: <BadgeCheck size={16} /> },
  ];

  return <section className="seller-workspace">
    <div className="seller-stats">
      <article><span>ANÚNCIOS ATIVOS</span><strong>{activeCount}</strong></article>
      <article><span>ESTOQUE DISPONÍVEL</span><strong>{stockCount}</strong></article>
      <article><span>PEDIDOS CARREGADOS</span><strong>{orders.length}</strong></article>
      <article><span>VALOR DOS PEDIDOS CARREGADOS</span><strong>{formatCurrency(orderTotal)}</strong></article>
    </div>
    <div className="seller-workspace-tabs" role="tablist" aria-label="Gerenciamento da loja">{tabs.map((item) => <button key={item.key} role="tab" aria-selected={tab === item.key} className={tab === item.key ? "active" : ""} onClick={() => setTab(item.key)}>{item.icon}{item.label}</button>)}</div>
    {error && <ErrorState message={error} onRetry={() => { setError(""); void loadListings(); }} />}
    {tab === "listings" && <>
      <div className="seller-section-heading"><div><span className="eyebrow">CATÁLOGO DA LOJA</span><h2>Seus anúncios</h2><p>Anúncios, disponibilidade e status atual. A autorização é validada pela loja associada à sua conta.</p></div><button className="button button-outline" onClick={() => { setEditing(null); setSelectedCard(null); setListingForm(emptyListing); setCards([]); }}><Plus size={16} /> Novo anúncio</button></div>
      {(selectedCard || editing) && <form className="seller-form listing-form" onSubmit={(event) => void saveListing(event)}>
        <div className="seller-form-title"><span className="eyebrow">{editing ? "EDITAR ANÚNCIO" : "NOVO ANÚNCIO"}</span><h2>{editing ? editing.cardName : selectedCard?.name ?? "Detalhes do anúncio"}</h2><p>{editing ? `${editing.editionCode} · ${editing.collectorNumber}` : "Defina preço, condição e quantidade disponível."}</p></div>
        <label>Título<input required maxLength={240} value={listingForm.title} onChange={(event) => setListingForm({ ...listingForm, title: event.target.value })} /></label>
        <label>Descrição<input maxLength={2000} value={listingForm.description} onChange={(event) => setListingForm({ ...listingForm, description: event.target.value })} /></label>
        <div className="input-row"><label>Condição<select value={listingForm.condition} onChange={(event) => setListingForm({ ...listingForm, condition: event.target.value })}>{["MINT", "NEAR_MINT", "EXCELLENT", "GOOD", "LIGHT_PLAYED", "PLAYED", "POOR"].map((item) => <option key={item}>{item}</option>)}</select></label><label>Idioma<input required maxLength={16} value={listingForm.language} onChange={(event) => setListingForm({ ...listingForm, language: event.target.value })} placeholder="Ex.: EN" /></label></div>
        <div className="input-row"><label>Variante<input required maxLength={100} value={listingForm.variant} onChange={(event) => setListingForm({ ...listingForm, variant: event.target.value })} /></label><label>Acabamento<input required maxLength={40} value={listingForm.finish} onChange={(event) => setListingForm({ ...listingForm, finish: event.target.value })} /></label></div>
        <div className="input-row"><label>Preço unitário (R$)<input required type="number" min="0.01" step="0.01" value={listingForm.unitPrice} onChange={(event) => setListingForm({ ...listingForm, unitPrice: event.target.value })} /></label><label>Quantidade disponível<input required type="number" min="1" step="1" value={listingForm.quantity} onChange={(event) => setListingForm({ ...listingForm, quantity: event.target.value })} /></label></div>
        <label>URLs HTTPS de imagens, uma por linha (opcional)<textarea rows={2} value={listingForm.imageUrls} onChange={(event) => setListingForm({ ...listingForm, imageUrls: event.target.value })} /></label>
        <div className="seller-form-actions"><button type="button" className="button button-outline" onClick={() => { setEditing(null); setSelectedCard(null); }}>Cancelar</button><button className="button button-primary" disabled={busy || !listingForm.language.trim()}>{busy ? "Salvando..." : editing ? "Salvar alterações" : "Criar rascunho"} <ArrowRight size={16} /></button></div>
      </form>}
      {!selectedCard && !editing && <form className="collection-search seller-catalog-search" onSubmit={(event) => void searchCatalog(event)}><label><StoreIcon size={16} /><input value={listingSearch} onChange={(event) => setListingSearch(event.target.value)} placeholder="Buscar carta por nome ou código para anunciar" required /></label><button className="button button-dark">Buscar carta</button></form>}
      {cards.length > 0 && !selectedCard && <div className="catalog-result-list">{cards.map((card) => <button className="catalog-result" key={card.id} onClick={() => chooseCard(card)}><strong>{card.name}</strong><span>{card.cardCode} · {card.rarity} · {card.printings.length} impressões</span></button>)}</div>}
      {selectedCard && !editing && <label className="printing-select">Impressão<select value={printingId} onChange={(event) => { const printing = selectedCard.printings.find((item) => item.id === event.target.value); setPrintingId(event.target.value); setListingForm((current) => ({ ...current, language: printing?.language || "", variant: printing?.variant || "STANDARD", finish: printing?.finish || "STANDARD" })); }}>{selectedCard.printings.map((item) => <option key={item.id} value={item.id}>{item.editionCode} · {item.collectorNumber} · {item.rarity} · {item.variant}</option>)}</select></label>}
      {loadingListings ? <LoadingState label="Carregando estoque..." /> : listings.length ? <div className="managed-listings">{listings.map((listing) => <article className="managed-listing" key={listing.id}><div className="managed-listing-main"><span className="store-type">{listing.editionCode} · {listing.collectorNumber}</span><h3>{listing.title}</h3><p>{listing.cardCode} · {listing.condition.replaceAll("_", " ")} · {listing.language} · {listing.variant}</p><small>{listing.available} disponível(is) · {listing.reserved} reservado(s)</small></div><strong>{formatCurrency(listing.unitPrice, listing.currency)}</strong><span className={`status-pill status-${listing.status.toLowerCase()}`}>{listing.status}</span><div className="managed-listing-actions">{listing.status !== "REMOVED" && listing.status !== "SOLD" && <button className="button button-outline" disabled={busy} onClick={() => startEdit(listing)}>Editar</button>}{listing.status === "ACTIVE" && <button className="button button-outline" disabled={busy} onClick={() => void changeStatus(listing, "PAUSED")}>Pausar</button>}{(listing.status === "PAUSED" || listing.status === "DRAFT") && <button className="button button-outline" disabled={busy} onClick={() => void changeStatus(listing, "ACTIVE")}>Ativar</button>}{listing.status !== "REMOVED" && listing.status !== "SOLD" && <button className="icon-button delete-rate" disabled={busy} aria-label="Remover anúncio" onClick={() => void removeListing(listing)}><Trash2 size={16} /></button>}</div></article>)}</div> : <p className="quiet-note">Ainda não há anúncios cadastrados para esta loja.</p>}
    </>}
    {tab === "orders" && <><div className="seller-section-heading"><div><span className="eyebrow">OPERAÇÃO DA LOJA</span><h2>Pedidos e envios</h2><p>Pedidos associados a esta loja. Etiquetas dependem do provedor de envio configurado.</p></div></div>{loadingOrders ? <LoadingState label="Consultando pedidos..." /> : orders.length ? <div className="seller-orders-list">{orders.map((order) => <article className="seller-order-panel" key={order.id}><div className="seller-order-panel-head"><div><span className="eyebrow">PEDIDO {order.id.slice(0, 8).toUpperCase()}</span><strong>{order.status.replaceAll("_", " ")}</strong></div><strong>{formatCurrency(order.itemsSubtotal)}</strong></div>{order.items.map((item) => <div className="seller-order-line" key={item.listingId}><span>{item.cardName} · {item.editionCode} · x{item.quantity}</span><strong>{formatCurrency(item.lineTotal)}</strong></div>)}<div className="seller-order-panel-foot"><span>Frete: {formatCurrency(order.shippingAmount)} · Loja recebe: {formatCurrency(order.sellerAmount)}</span>{["PAID", "PROCESSING"].includes(order.status) && <button className="button button-outline" disabled={busy} onClick={() => void createShipment(order)}><PackageCheck size={15} /> Solicitar etiqueta</button>}</div>{shipments[order.id] && <p className="shipment-state"><PackageCheck size={14} /> {shipments[order.id].status} · {shipments[order.id].carrier || shipments[order.id].provider}{shipments[order.id].trackingCode && ` · Rastreio ${shipments[order.id].trackingCode}`}</p>}</article>)}</div> : <p className="quiet-note">Nenhum pedido associado a esta loja.</p>}</>}
    {tab === "reviews" && <><div className="seller-section-heading"><div><span className="eyebrow">REPUTAÇÃO</span><h2>Avaliações recebidas</h2><p>Avaliações públicas vinculadas a compras concluídas ou elegíveis.</p></div></div>{loadingReviews ? <LoadingState label="Carregando avaliações..." /> : reviews.length ? <div className="review-grid">{reviews.map((review) => <article className="review-card" key={review.id}><span className="review-stars" aria-label={`${review.rating} de 5 estrelas`}>{"★".repeat(review.rating)}{"☆".repeat(5 - review.rating)}</span><p>{review.comment || "Avaliação sem comentário."}</p><time>{new Date(review.createdAt).toLocaleDateString("pt-BR")}</time></article>)}</div> : <p className="quiet-note">Sua loja ainda não recebeu avaliações públicas.</p>}</>}
  </section>;
}
