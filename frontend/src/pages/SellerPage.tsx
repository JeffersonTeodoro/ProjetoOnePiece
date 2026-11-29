import { useEffect, useState } from "react";
import { ArrowRight, BadgeCheck, CirclePlus, MapPinned, Pencil, Plus, Store as StoreIcon, Trash2 } from "lucide-react";
import { api } from "../api/client";
import { ErrorState, LoadingState } from "../components/Feedback";
import { SellerWorkspace } from "../components/SellerWorkspace";
import type { PublicStore } from "../api/types";

interface Store extends PublicStore {
  status: string;
  sellerStatus: string;
}

interface ShippingRate {
  id: string;
  label: string;
  postalCodeStart: string;
  postalCodeEnd: string;
  amount: number;
  estimatedDeliveryDays: number | null;
  active: boolean;
}

const EMPTY_RATE = { label: "", postalCodeStart: "", postalCodeEnd: "", amount: "", estimatedDeliveryDays: "" };

export function SellerPage() {
  const [stores, setStores] = useState<Store[]>([]);
  const [selectedStoreId, setSelectedStoreId] = useState("");
  const [rates, setRates] = useState<ShippingRate[]>([]);
  const [loading, setLoading] = useState(true);
  const [ratesLoading, setRatesLoading] = useState(false);
  const [createStore, setCreateStore] = useState(false);
  const [editingRate, setEditingRate] = useState<string | null>(null);
  const [rateFormOpen, setRateFormOpen] = useState(false);
  const [rateForm, setRateForm] = useState(EMPTY_RATE);
  const [sellerType, setSellerType] = useState<"BUSINESS" | "INDIVIDUAL">("INDIVIDUAL");
  const [storeForm, setStoreForm] = useState({ displayName: "", legalName: "", name: "", slug: "", description: "" });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  async function loadStores() {
    setLoading(true);
    setError("");
    try {
      const response = await api.get<Store[]>("/stores/me");
      setStores(response);
      setSelectedStoreId((current) => response.some((store) => store.id === current) ? current : response[0]?.id ?? "");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar suas lojas.");
    } finally {
      setLoading(false);
    }
  }

  async function loadRates(storeId: string) {
    if (!storeId) return;
    setRatesLoading(true);
    setError("");
    try {
      setRates(await api.get<ShippingRate[]>(`/stores/${storeId}/shipping-rates`));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar as tarifas.");
    } finally {
      setRatesLoading(false);
    }
  }

  useEffect(() => { void loadStores(); }, []);
  useEffect(() => { if (selectedStoreId) void loadRates(selectedStoreId); }, [selectedStoreId]);

  async function submitStore(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const created = await api.post<Store>("/stores", {
        sellerType,
        ...storeForm,
        legalName: sellerType === "BUSINESS" ? storeForm.legalName : null,
        address: null,
      });
      setStores((current) => [created, ...current]);
      setSelectedStoreId(created.id);
      setCreateStore(false);
      setStoreForm({ displayName: "", legalName: "", name: "", slug: "", description: "" });
      setNotice("Loja criada. Ela ficará visível após a aprovação da plataforma.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível criar a loja.");
    } finally {
      setBusy(false);
    }
  }

  async function submitRate(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedStoreId) return;
    setBusy(true);
    setError("");
    setNotice("");
    const body = {
      label: rateForm.label,
      postalCodeStart: rateForm.postalCodeStart,
      postalCodeEnd: rateForm.postalCodeEnd,
      amount: Number(rateForm.amount),
      estimatedDeliveryDays: rateForm.estimatedDeliveryDays === "" ? null : Number(rateForm.estimatedDeliveryDays),
    };
    try {
      if (editingRate) {
        await api.put(`/stores/${selectedStoreId}/shipping-rates/${editingRate}`, body);
        setNotice("Tarifa atualizada.");
      } else {
        await api.post(`/stores/${selectedStoreId}/shipping-rates`, body);
        setNotice("Tarifa adicionada à loja.");
      }
      setRateForm(EMPTY_RATE);
      setEditingRate(null);
      setRateFormOpen(false);
      await loadRates(selectedStoreId);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível salvar a tarifa.");
    } finally {
      setBusy(false);
    }
  }

  async function deactivateRate(rateId: string) {
    if (!selectedStoreId) return;
    setBusy(true);
    setError("");
    try {
      await api.delete(`/stores/${selectedStoreId}/shipping-rates/${rateId}`);
      setNotice("Tarifa desativada.");
      await loadRates(selectedStoreId);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível desativar a tarifa.");
    } finally {
      setBusy(false);
    }
  }

  function editRate(rate: ShippingRate) {
    setEditingRate(rate.id);
    setRateForm({
      label: rate.label,
      postalCodeStart: rate.postalCodeStart,
      postalCodeEnd: rate.postalCodeEnd,
      amount: String(rate.amount),
      estimatedDeliveryDays: rate.estimatedDeliveryDays === null ? "" : String(rate.estimatedDeliveryDays),
    });
    setRateFormOpen(true);
  }

  function updateStoreName(value: string) {
    setStoreForm((current) => ({
      ...current,
      name: value,
      slug: current.slug || value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, ""),
    }));
  }

  if (loading) return <LoadingState label="Abrindo sua área de vendedor..." />;

  return <section className="content-page seller-page">
    <div className="page-title"><div><span className="eyebrow">SUA OPERAÇÃO</span><h1>Área do vendedor</h1></div><button className="button button-dark" onClick={() => setCreateStore((current) => !current)}><CirclePlus size={16} /> {createStore ? "Cancelar" : "Nova loja"}</button></div>
    <p className="seller-intro">Gerencie sua loja e configure o frete que seus compradores verão no checkout.</p>
    {error && <ErrorState message={error} />}
    {notice && <div className="inline-notice" role="status"><BadgeCheck size={16} /> {notice}</div>}
    {createStore && <form className="seller-form" onSubmit={(event) => void submitStore(event)}>
      <div className="seller-form-title"><span className="eyebrow">COMECE A VENDER</span><h2>Cadastre sua loja.</h2><p>A nova loja ficará pendente até ser revisada pela plataforma.</p></div>
      <div className="input-row"><label>Tipo de vendedor<select value={sellerType} onChange={(event) => setSellerType(event.target.value as "BUSINESS" | "INDIVIDUAL")}><option value="INDIVIDUAL">Vendedor individual</option><option value="BUSINESS">Loja ou empresa</option></select></label><label>Nome público<input required maxLength={160} value={storeForm.displayName} onChange={(event) => setStoreForm({ ...storeForm, displayName: event.target.value })} /></label></div>
      {sellerType === "BUSINESS" && <label>Razão social<input required maxLength={200} value={storeForm.legalName} onChange={(event) => setStoreForm({ ...storeForm, legalName: event.target.value })} /></label>}
      <div className="input-row"><label>Nome da loja<input required maxLength={160} value={storeForm.name} onChange={(event) => updateStoreName(event.target.value)} /></label><label>Endereço da loja (slug)<input required pattern="[a-z0-9]+(?:-[a-z0-9]+)*" maxLength={100} value={storeForm.slug} onChange={(event) => setStoreForm({ ...storeForm, slug: event.target.value })} /></label></div>
      <label>Descrição<input maxLength={2000} value={storeForm.description} onChange={(event) => setStoreForm({ ...storeForm, description: event.target.value })} /></label>
      <button className="button button-primary" disabled={busy}>{busy ? "Criando..." : "Criar loja"} <ArrowRight size={16} /></button>
    </form>}
    {!stores.length && !createStore ? <div className="seller-empty"><StoreIcon size={28} /><h2>Sua próxima aventura começa com uma loja.</h2><p>Crie seu perfil de vendedor para começar a preparar anúncios e definir entregas.</p><button className="button button-primary" onClick={() => setCreateStore(true)}>Cadastrar loja <ArrowRight size={16} /></button></div> : null}
    {!!stores.length && <>
      <div className="store-picker">
        <label><StoreIcon size={17} /> Loja selecionada
          <select value={selectedStoreId} onChange={(event) => { setSelectedStoreId(event.target.value); setRateFormOpen(false); }}>
            {stores.map((store) => <option value={store.id} key={store.id}>{store.name}</option>)}
          </select>
        </label>
        {stores.find((store) => store.id === selectedStoreId) && <span className={`status-pill status-${stores.find((store) => store.id === selectedStoreId)?.status.toLowerCase()}`}>{stores.find((store) => store.id === selectedStoreId)?.status}</span>}
      </div>
      <div className="seller-section-heading"><div><span className="eyebrow">ENTREGA POR CEP</span><h2>Tarifas de frete</h2><p>Faixas inclusivas, em BRL. Cada faixa ativa da loja precisa ser única.</p></div>
        {!rateFormOpen && <button className="button button-outline" onClick={() => { setEditingRate(null); setRateForm(EMPTY_RATE); setRateFormOpen(true); }}><Plus size={16} /> Nova tarifa</button>}
      </div>
      {rateFormOpen && <form className="seller-form rate-form" onSubmit={(event) => void submitRate(event)}>
        <div className="seller-form-title"><span className="eyebrow">{editingRate ? "EDITAR TARIFA" : "NOVA TARIFA"}</span><h2>{editingRate ? "Atualize a faixa." : "Defina uma faixa de entrega."}</h2><p>Use CEP inicial e final com ou sem hífen. Exemplo: 01000-000.</p></div>
        <label>Nome da tarifa<input required maxLength={120} value={rateForm.label} onChange={(event) => setRateForm({ ...rateForm, label: event.target.value })} placeholder="Ex.: Região metropolitana" /></label>
        <div className="input-row"><label>CEP inicial<input required pattern="\d{5}-?\d{3}" placeholder="01000-000" value={rateForm.postalCodeStart} onChange={(event) => setRateForm({ ...rateForm, postalCodeStart: event.target.value })} /></label><label>CEP final<input required pattern="\d{5}-?\d{3}" placeholder="09999-999" value={rateForm.postalCodeEnd} onChange={(event) => setRateForm({ ...rateForm, postalCodeEnd: event.target.value })} /></label></div>
        <div className="input-row"><label>Valor do frete (R$)<input required type="number" min="0" step="0.01" value={rateForm.amount} onChange={(event) => setRateForm({ ...rateForm, amount: event.target.value })} /></label><label>Prazo estimado (dias, opcional)<input type="number" min="0" step="1" value={rateForm.estimatedDeliveryDays} onChange={(event) => setRateForm({ ...rateForm, estimatedDeliveryDays: event.target.value })} /></label></div>
        <div className="seller-form-actions"><button type="button" className="button button-outline" onClick={() => { setRateFormOpen(false); setEditingRate(null); }}>Cancelar</button><button className="button button-primary" disabled={busy}>{busy ? "Salvando..." : editingRate ? "Salvar alterações" : "Adicionar tarifa"} <ArrowRight size={16} /></button></div>
      </form>}
      {ratesLoading ? <LoadingState label="Carregando faixas de CEP..." /> : rates.length ? <div className="rates-list">{rates.map((rate) => <article className={`rate-row ${rate.active ? "" : "rate-inactive"}`} key={rate.id}>
        <div className="rate-marker"><MapPinned size={18} /></div><div className="rate-info"><strong>{rate.label}</strong><span>CEP {rate.postalCodeStart} até {rate.postalCodeEnd}</span>{rate.estimatedDeliveryDays !== null && <small>Prazo estimado: {rate.estimatedDeliveryDays} dias</small>}</div>
        <strong className="rate-amount">{new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(rate.amount)}</strong>
        <span className={`status-pill ${rate.active ? "status-confirmed" : ""}`}>{rate.active ? "ATIVA" : "INATIVA"}</span>
        {rate.active && <div className="rate-actions"><button className="icon-button" disabled={busy} onClick={() => editRate(rate)} title="Editar tarifa"><Pencil size={16} /></button><button className="icon-button delete-rate" disabled={busy} onClick={() => void deactivateRate(rate.id)} title="Desativar tarifa"><Trash2 size={16} /></button></div>}
      </article>)}</div> : <div className="seller-empty compact"><MapPinned size={25} /><h2>Configure a primeira faixa de CEP.</h2><p>Sem uma tarifa aplicável, o checkout desta loja não poderá ser concluído.</p><button className="button button-outline" onClick={() => setRateFormOpen(true)}>Adicionar tarifa <Plus size={15} /></button></div>}
      {stores.filter((store) => store.id === selectedStoreId).map((store) => <SellerWorkspace
        key={store.id}
        store={store}
        onMessage={setNotice}
      />)}
    </>}
  </section>;
}
