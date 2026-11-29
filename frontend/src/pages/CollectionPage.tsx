import { useCallback, useEffect, useMemo, useState } from "react";
import { ArrowRight, Heart, Plus, Search, Trash2 } from "lucide-react";
import { Link } from "react-router-dom";
import { api, formatCurrency, queryString } from "../api/client";
import type { ApiPage, Card, CollectionHistory, CollectionItem, CollectionSummary, Printing } from "../api/types";
import { ErrorState, LoadingState } from "../components/Feedback";

type DesiredCard = { printingId: string; cardName: string; cardCode: string; editionCode: string; rarity: string };
const WISHLIST_KEY = "opm.collection.wishlist";
const conditions = ["MINT", "NEAR_MINT", "EXCELLENT", "GOOD", "LIGHT_PLAYED", "PLAYED", "POOR"];

function readWishlist(): DesiredCard[] {
  try {
    const saved: unknown = JSON.parse(localStorage.getItem(WISHLIST_KEY) || "[]");
    if (!Array.isArray(saved)) return [];
    return saved.filter((item): item is DesiredCard => typeof item === "object" && item !== null
      && typeof item.printingId === "string" && typeof item.cardName === "string"
      && typeof item.cardCode === "string" && typeof item.editionCode === "string" && typeof item.rarity === "string");
  } catch {
    return [];
  }
}

export function CollectionPage() {
  const [summary, setSummary] = useState<CollectionSummary | null>(null);
  const [items, setItems] = useState<CollectionItem[]>([]);
  const [ownedPrintings, setOwnedPrintings] = useState<Set<string>>(new Set());
  const [history, setHistory] = useState<CollectionHistory | null>(null);
  const [wishlist, setWishlist] = useState<DesiredCard[]>(readWishlist);
  const [cards, setCards] = useState<Card[]>([]);
  const [selectedCard, setSelectedCard] = useState<Card | null>(null);
  const [selectedPrintingId, setSelectedPrintingId] = useState("");
  const [search, setSearch] = useState("");
  const [filterName, setFilterName] = useState("");
  const [filterEdition, setFilterEdition] = useState("");
  const [filterRarity, setFilterRarity] = useState("");
  const [favoriteOnly, setFavoriteOnly] = useState("");
  const [condition, setCondition] = useState("NEAR_MINT");
  const [language, setLanguage] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [paidPrice, setPaidPrice] = useState("");
  const [editingItem, setEditingItem] = useState<CollectionItem | null>(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const filters = queryString({ name: filterName, edition: filterEdition, rarity: filterRarity, favorite: favoriteOnly, page: 0, size: 100 });
      const [summaryResponse, itemResponse, historyResponse] = await Promise.all([
        api.get<CollectionSummary>("/collections/me"),
        api.get<ApiPage<CollectionItem>>(`/collections/me/items?${filters}`),
        api.get<CollectionHistory>("/collections/me/history"),
      ]);
      const filteredItems = [...itemResponse.content];
      for (let nextPage = 1; nextPage < itemResponse.totalPages; nextPage += 1) {
        const pageResult = await api.get<ApiPage<CollectionItem>>(`/collections/me/items?${queryString({ name: filterName, edition: filterEdition, rarity: filterRarity, favorite: favoriteOnly, page: nextPage, size: 100 })}`);
        filteredItems.push(...pageResult.content);
      }
      let allItems = filteredItems;
      if (filterName || filterEdition || filterRarity || favoriteOnly) {
        const firstOwnedPage = await api.get<ApiPage<CollectionItem>>("/collections/me/items?page=0&size=100");
        allItems = [...firstOwnedPage.content];
        for (let nextPage = 1; nextPage < firstOwnedPage.totalPages; nextPage += 1) {
          const pageResult = await api.get<ApiPage<CollectionItem>>(`/collections/me/items?page=${nextPage}&size=100`);
          allItems.push(...pageResult.content);
        }
      }
      setSummary(summaryResponse);
      setItems(filteredItems);
      setOwnedPrintings(new Set(allItems.map((item) => item.printingId)));
      setHistory(historyResponse);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar sua coleção.");
    } finally {
      setLoading(false);
    }
  }, [favoriteOnly, filterEdition, filterName, filterRarity]);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => { localStorage.setItem(WISHLIST_KEY, JSON.stringify(wishlist)); }, [wishlist]);

  const missingDesired = wishlist.filter((card) => !ownedPrintings.has(card.printingId));

  async function searchCards(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const codeSearch = /^[A-Z]{1,5}\d{1,4}-?\d+/i.test(search.trim());
      const result = await api.get<ApiPage<Card>>(`/cards?${queryString({ name: codeSearch ? undefined : search, code: codeSearch ? search : undefined, page: 0, size: 20 })}`);
      setCards(result.content);
      setSelectedCard(null);
      setSelectedPrintingId("");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível pesquisar o catálogo.");
    }
  }

  function chooseCard(card: Card) {
    setSelectedCard(card);
    setSelectedPrintingId(card.printings[0]?.id ?? "");
    setLanguage(card.printings[0]?.language ?? "");
  }

  function selectedPrinting(): Printing | undefined {
    return selectedCard?.printings.find((printing) => printing.id === selectedPrintingId);
  }

  function addToWishlist() {
    const printing = selectedPrinting();
    if (!selectedCard || !printing) return;
    setWishlist((current) => current.some((item) => item.printingId === printing.id) ? current : [
      ...current,
      { printingId: printing.id, cardName: selectedCard.name, cardCode: selectedCard.cardCode, editionCode: printing.editionCode, rarity: printing.rarity },
    ]);
    setNotice("Carta adicionada à lista de desejos deste navegador.");
  }

  async function saveItem(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const printing = selectedPrinting();
    if (!selectedCard || !printing || !language.trim()) return;
    setBusy(true);
    setError("");
    try {
      await api.post<CollectionItem>("/collections/me/items", {
        printingId: printing.id,
        quantity,
        condition,
        language: language.trim(),
        variant: printing.variant || "STANDARD",
        paidUnitPrice: paidPrice ? Number(paidPrice) : null,
        acquiredAt: null,
        favorite: false,
        notes: null,
        categoryId: null,
      });
      setSelectedCard(null);
      setCards([]);
      setSearch("");
      setPaidPrice("");
      setQuantity(1);
      setNotice("Carta adicionada à sua coleção.");
      await load();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível adicionar a carta.");
    } finally {
      setBusy(false);
    }
  }

  async function updateItem(item: CollectionItem, changes: Partial<CollectionItem>) {
    setBusy(true);
    setError("");
    try {
      await api.put<CollectionItem>(`/collections/me/items/${item.id}`, {
        printingId: item.printingId,
        quantity: changes.quantity ?? item.quantity,
        condition: changes.condition ?? item.condition,
        language: changes.language ?? item.language,
        variant: item.variant || "STANDARD",
        paidUnitPrice: item.paidUnitPrice,
        acquiredAt: item.acquiredAt,
        favorite: changes.favorite ?? item.favorite,
        notes: item.notes,
        categoryId: item.category?.id ?? null,
      });
      setEditingItem(null);
      setNotice("Coleção atualizada.");
      await load();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível atualizar a carta.");
    } finally {
      setBusy(false);
    }
  }

  async function removeItem(item: CollectionItem) {
    if (!window.confirm(`Remover ${item.cardName} da coleção?`)) return;
    setBusy(true);
    try {
      await api.delete(`/collections/me/items/${item.id}`);
      setNotice("Carta removida.");
      await load();
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível remover a carta.");
    } finally {
      setBusy(false);
    }
  }

  const prices = useMemo(
    () => [...(history?.prices ?? [])].sort((first, second) => first.capturedAt.localeCompare(second.capturedAt)),
    [history],
  );
  const chart = useMemo(() => {
    if (prices.length < 2) return "";
    const min = Math.min(...prices.map((point) => point.estimatedValue));
    const max = Math.max(...prices.map((point) => point.estimatedValue));
    const span = max - min || 1;
    return prices.map((point, index) => {
      const x = (index / (prices.length - 1)) * 100;
      const y = 34 - ((point.estimatedValue - min) / span) * 28;
      return `${index ? "L" : "M"} ${x.toFixed(2)} ${y.toFixed(2)}`;
    }).join(" ");
  }, [prices]);

  if (loading && !summary) return <section className="content-page"><LoadingState label="Abrindo seu álbum..." /></section>;

  return (
    <section className="content-page collection-page">
      <header className="page-title"><div><span className="eyebrow">DIÁRIO DO COLECIONADOR</span><h1>Sua coleção</h1><p className="page-lead">Organize suas impressões e acompanhe valores registrados na plataforma.</p></div><Link to="/?name=" className="button button-outline">Explorar cartas <ArrowRight size={16} /></Link></header>
      {error && <ErrorState message={error} onRetry={() => void load()} />}
      {notice && <p className="inline-notice" role="status">{notice}</p>}
      {summary && <div className="collection-stats">
        <article><span>IMPRESSÕES ÚNICAS</span><strong>{summary.uniquePrintings}</strong></article>
        <article><span>CARTAS NO ÁLBUM</span><strong>{summary.totalCards}</strong></article>
        <article><span>VALOR ESTIMADO</span><strong>{formatCurrency(summary.estimatedMarketValue)}</strong><small>{summary.priceObservedAt ? `Atualizado ${new Date(summary.priceObservedAt).toLocaleDateString("pt-BR")}` : "Sem atualização de preço registrada"} · {summary.priceSource || "fonte indisponível"}</small></article>
        <article><span>VALOR INVESTIDO</span><strong>{formatCurrency(summary.totalInvested)}</strong></article>
      </div>}
      <div className="collection-panels">
        <section className="panel collection-chart"><div className="section-heading"><div><span className="eyebrow">VALORIZAÇÃO REGISTRADA</span><h2>Histórico da coleção</h2></div></div>
          {prices.length > 1 ? <><svg className="value-chart" viewBox="0 0 100 40" role="img" aria-label="Histórico real do valor estimado da coleção"><path d={chart} /><circle cx="100" cy={Number(chart.split(" ").at(-1)) || 6} r="1.5" /></svg><div className="chart-labels"><span><strong>{formatCurrency(prices[0].estimatedValue)}</strong>{new Date(prices[0].capturedAt).toLocaleDateString("pt-BR")}</span><span><strong>{formatCurrency(prices[prices.length - 1].estimatedValue)}</strong>{new Date(prices[prices.length - 1].capturedAt).toLocaleDateString("pt-BR")}</span></div><p className="quiet-note">Baseado em snapshots de referência realmente registrados; não representa vendas realizadas.</p></> : <p className="quiet-note">O gráfico aparece quando houver ao menos dois snapshots de valor registrados.</p>}
        </section>
        <section className="panel wishlist-panel"><div className="section-heading"><div><span className="eyebrow">OBJETIVOS DA JORNADA</span><h2>Lista de desejos</h2></div><span className="missing-count">{missingDesired.length} faltantes</span></div><p className="quiet-note">Salva neste navegador. Os itens vêm do catálogo e são comparados com suas impressões cadastradas.</p>
          {wishlist.length ? <div className="wishlist-list">{wishlist.map((card) => <div className="wishlist-item" key={card.printingId}><Heart size={15} /><span><strong>{card.cardName}</strong><small>{card.cardCode} · {card.editionCode} · {card.rarity}</small></span><em>{ownedPrintings.has(card.printingId) ? "Na coleção" : "Faltante"}</em><button aria-label={`Remover ${card.cardName} da lista de desejos`} onClick={() => setWishlist((current) => current.filter((entry) => entry.printingId !== card.printingId))}><Trash2 size={15} /></button></div>)}</div> : <p className="quiet-note">Pesquise uma carta abaixo e salve uma impressão para iniciar sua lista.</p>}
        </section>
      </div>
      <section className="panel collection-add"><div className="section-heading"><div><span className="eyebrow">ADICIONAR AO ÁLBUM</span><h2>Registrar uma carta</h2></div></div>
        <form className="collection-search" onSubmit={(event) => void searchCards(event)}><label><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar por nome ou código no catálogo" required /></label><button className="button button-dark"><Search size={15} /> Buscar</button></form>
        {cards.length > 0 && <div className="catalog-result-list">{cards.map((card) => <button className={`catalog-result ${selectedCard?.id === card.id ? "is-selected" : ""}`} key={card.id} onClick={() => chooseCard(card)}><strong>{card.name}</strong><span>{card.cardCode} · {card.rarity} · {card.printings.length} impressões</span></button>)}</div>}
        {selectedCard && <form className="collection-entry-form" onSubmit={(event) => void saveItem(event)}><div className="input-row">
          <label>Impressão<select required value={selectedPrintingId} onChange={(event) => { const printing = selectedCard.printings.find((entry) => entry.id === event.target.value); setSelectedPrintingId(event.target.value); setLanguage(printing?.language ?? ""); }}><option value="">Selecione</option>{selectedCard.printings.map((printing) => <option key={printing.id} value={printing.id}>{printing.editionCode} · {printing.collectorNumber} · {printing.rarity} · {printing.variant}</option>)}</select></label>
          <label>Condição<select value={condition} onChange={(event) => setCondition(event.target.value)}>{conditions.map((value) => <option key={value} value={value}>{value.replaceAll("_", " ")}</option>)}</select></label>
          <label>Idioma<input required maxLength={16} value={language} onChange={(event) => setLanguage(event.target.value)} placeholder="Ex.: EN, JP, PT" /></label>
          <label>Quantidade<input type="number" min="1" value={quantity} onChange={(event) => setQuantity(Number(event.target.value))} required /></label>
          <label>Preço pago por unidade (opcional)<input type="number" min="0" step="0.01" value={paidPrice} onChange={(event) => setPaidPrice(event.target.value)} placeholder="0,00" /></label>
        </div><div className="entry-actions"><button type="button" className="button button-outline" onClick={addToWishlist}><Heart size={15} /> Lista de desejos</button><button className="button button-primary" disabled={busy || !selectedPrintingId || !language.trim()}><Plus size={16} /> {busy ? "Salvando..." : "Adicionar à coleção"}</button></div></form>}
      </section>
      <section className="panel collection-items"><div className="section-heading"><div><span className="eyebrow">SEU ÁLBUM</span><h2>Cartas adquiridas</h2></div><span className="catalog-count">{summary?.totalCards ?? 0} cópias · {summary?.uniquePrintings ?? 0} impressões</span></div>
        <form className="collection-filters" onSubmit={(event) => { event.preventDefault(); void load(); }}><input placeholder="Nome" value={filterName} onChange={(event) => setFilterName(event.target.value)} /><input placeholder="Edição" value={filterEdition} onChange={(event) => setFilterEdition(event.target.value)} /><input placeholder="Raridade" value={filterRarity} onChange={(event) => setFilterRarity(event.target.value)} /><select aria-label="Filtrar favoritos" value={favoriteOnly} onChange={(event) => setFavoriteOnly(event.target.value)}><option value="">Todas</option><option value="true">Favoritas</option><option value="false">Não favoritas</option></select><button className="button button-outline">Filtrar</button></form>
        {items.length ? <div className="collection-table-wrap"><table className="collection-table"><thead><tr><th>Carta / impressão</th><th>Condição</th><th>Idioma</th><th>Cópias</th><th>Pago / un.</th><th>Ações</th></tr></thead><tbody>{items.map((item) => <tr key={item.id}><td><strong>{item.cardName}</strong><small>{item.cardCode} · {item.editionCode} · {item.collectorNumber} · {item.rarity}</small></td><td>{item.condition.replaceAll("_", " ")}</td><td>{item.language}</td><td>{item.quantity}</td><td>{item.paidUnitPrice === null ? "—" : formatCurrency(item.paidUnitPrice)}</td><td className="table-actions"><button title={item.favorite ? "Remover dos favoritos" : "Marcar favorito"} disabled={busy} onClick={() => void updateItem(item, { favorite: !item.favorite })}><Heart size={16} fill={item.favorite ? "currentColor" : "none"} /></button><button title="Editar quantidade e condição" disabled={busy} onClick={() => setEditingItem(item)}>Editar</button><button title="Remover carta" disabled={busy} onClick={() => void removeItem(item)}><Trash2 size={16} /></button></td></tr>)}</tbody></table></div> : <p className="quiet-note">Nenhuma carta registrada com os filtros atuais.</p>}
      </section>
      {editingItem && <div className="modal-backdrop" role="presentation" onClick={(event) => { if (event.target === event.currentTarget) setEditingItem(null); }}><form className="edit-collection-modal" onSubmit={(event) => { event.preventDefault(); const data = new FormData(event.currentTarget); void updateItem(editingItem, { quantity: Number(data.get("quantity")), condition: String(data.get("condition")), language: String(data.get("language")) }); }}><span className="eyebrow">ATUALIZAR REGISTRO</span><h2>{editingItem.cardName}</h2><label>Quantidade<input name="quantity" type="number" min="1" defaultValue={editingItem.quantity} required /></label><label>Condição<select name="condition" defaultValue={editingItem.condition}>{conditions.map((value) => <option key={value}>{value}</option>)}</select></label><label>Idioma<input name="language" maxLength={16} defaultValue={editingItem.language} required /></label><div className="entry-actions"><button type="button" className="button button-outline" onClick={() => setEditingItem(null)}>Cancelar</button><button className="button button-primary" disabled={busy}>Salvar alterações</button></div></form></div>}
    </section>
  );
}
