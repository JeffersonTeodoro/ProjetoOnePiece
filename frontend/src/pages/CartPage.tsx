import { useCallback, useEffect, useState } from "react";
import { ArrowRight, MapPin, Minus, Plus, ShoppingBag, Trash2 } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { api, formatCurrency } from "../api/client";
import type { Address, Cart } from "../api/types";
import { ErrorState, EmptyState, LoadingState } from "../components/Feedback";

const EMPTY_ADDRESS = {
  label: "Casa",
  recipient: "",
  phone: "",
  street: "",
  number: "",
  complement: "",
  district: "",
  city: "",
  state: "",
  postalCode: "",
  countryCode: "BR",
  defaultAddress: true,
};

export function CartPage() {
  const navigate = useNavigate();
  const [cart, setCart] = useState<Cart | null>(null);
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [selectedAddressId, setSelectedAddressId] = useState("");
  const [loading, setLoading] = useState(true);
  const [busyItem, setBusyItem] = useState("");
  const [checkingOut, setCheckingOut] = useState(false);
  const [creatingAddress, setCreatingAddress] = useState(false);
  const [address, setAddress] = useState(EMPTY_ADDRESS);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [nextCart, nextAddresses] = await Promise.all([
        api.get<Cart>("/cart"),
        api.get<Address[]>("/users/me/addresses"),
      ]);
      setCart(nextCart);
      setAddresses(nextAddresses);
      setSelectedAddressId((current) => current || nextAddresses.find((item) => item.defaultAddress)?.id || nextAddresses[0]?.id || "");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível carregar seu carrinho.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  async function updateQuantity(itemId: string, quantity: number) {
    if (quantity < 1) return removeItem(itemId);
    setBusyItem(itemId);
    try {
      setCart(await api.put<Cart>("/cart/items/" + itemId, { quantity }));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível atualizar o carrinho.");
    } finally {
      setBusyItem("");
    }
  }

  async function removeItem(itemId: string) {
    setBusyItem(itemId);
    try {
      await api.delete(`/cart/items/${itemId}`);
      setCart(await api.get<Cart>("/cart"));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível remover este item.");
    } finally {
      setBusyItem("");
    }
  }

  async function saveAddress(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const created = await api.post<Address>("/users/me/addresses", address);
      setAddresses((current) => [created, ...current]);
      setSelectedAddressId(created.id);
      setCreatingAddress(false);
      setAddress(EMPTY_ADDRESS);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível salvar o endereço.");
    }
  }

  async function checkout() {
    if (!selectedAddressId || !cart?.items.length) return;
    setCheckingOut(true);
    setError("");
    try {
      const idempotencyKey = sessionStorage.getItem("opm.checkout-key") ?? crypto.randomUUID();
      sessionStorage.setItem("opm.checkout-key", idempotencyKey);
      const order = await api.post<{ id: string }>("/checkout", {
        addressId: selectedAddressId,
        idempotencyKey,
      });
      sessionStorage.removeItem("opm.checkout-key");
      navigate(`/orders/${order.id}`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível iniciar o checkout.");
    } finally {
      setCheckingOut(false);
    }
  }

  if (loading) return <LoadingState label="Carregando seu carrinho..." />;
  if (error && !cart) return <section className="content-page"><ErrorState message={error} onRetry={() => void load()} /></section>;

  return (
    <section className="content-page">
      <div className="page-title"><div><span className="eyebrow">SUA JORNADA</span><h1>Carrinho</h1></div><Link className="back-link" to="/"><ArrowRight className="back-arrow" size={16} /> Continuar explorando</Link></div>
      {error && <ErrorState message={error} />}
      {!cart?.items.length ? <EmptyState title="Seu carrinho está vazio." text="Explore o catálogo e encontre uma carta para levar para casa." /> : (
        <div className="cart-layout">
          <div className="cart-items">
            {cart.items.map((item) => (
              <article className="cart-item" key={item.id}>
                <div className="cart-item-art"><ShoppingBag size={21} /></div>
                <div className="cart-item-info">
                  <span className="eyebrow">{item.editionCode} · {item.collectorNumber}</span>
                  <h2>{item.cardName}</h2><p>Vendido por <strong>{item.storeName}</strong></p>
                  <div className="quantity-control">
                    <button disabled={busyItem === item.id || item.quantity <= 1} onClick={() => void updateQuantity(item.id, item.quantity - 1)} aria-label="Diminuir quantidade"><Minus size={14} /></button>
                    <span>{busyItem === item.id ? "…" : item.quantity}</span>
                    <button disabled={busyItem === item.id} onClick={() => void updateQuantity(item.id, item.quantity + 1)} aria-label="Aumentar quantidade"><Plus size={14} /></button>
                    <button className="remove-item" disabled={busyItem === item.id} onClick={() => void removeItem(item.id)} aria-label="Remover item"><Trash2 size={15} /> Remover</button>
                  </div>
                </div>
                <strong className="cart-item-price">{formatCurrency(item.subtotal, cart.currency)}</strong>
              </article>
            ))}
          </div>
          <aside className="checkout-panel">
            <span className="eyebrow">RESUMO DO PEDIDO</span>
            <h2>Quase seu.</h2>
            <div className="checkout-total"><span>Subtotal dos itens</span><strong>{formatCurrency(cart.subtotal, cart.currency)}</strong></div>
            <p className="shipping-note">O frete será calculado por loja a partir do seu CEP.</p>
            <div className="address-heading"><h3><MapPin size={17} /> Entrega</h3><button className="text-button" onClick={() => setCreatingAddress((open) => !open)}>{creatingAddress ? "Cancelar" : "+ Novo endereço"}</button></div>
            {creatingAddress ? <form className="form-stack address-form" onSubmit={(event) => void saveAddress(event)}>
              <div className="input-row"><label>Destinatário<input required maxLength={160} value={address.recipient} onChange={(event) => setAddress({ ...address, recipient: event.target.value })} /></label><label>Telefone<input required maxLength={30} value={address.phone} onChange={(event) => setAddress({ ...address, phone: event.target.value })} /></label></div>
              <label>Rua<input required maxLength={200} value={address.street} onChange={(event) => setAddress({ ...address, street: event.target.value })} /></label>
              <div className="input-row"><label>Número<input required maxLength={30} value={address.number} onChange={(event) => setAddress({ ...address, number: event.target.value })} /></label><label>Complemento<input maxLength={100} value={address.complement} onChange={(event) => setAddress({ ...address, complement: event.target.value })} /></label></div>
              <label>Bairro<input required maxLength={100} value={address.district} onChange={(event) => setAddress({ ...address, district: event.target.value })} /></label>
              <div className="input-row"><label>Cidade<input required maxLength={100} value={address.city} onChange={(event) => setAddress({ ...address, city: event.target.value })} /></label><label>Estado<input required maxLength={100} value={address.state} onChange={(event) => setAddress({ ...address, state: event.target.value })} /></label></div>
              <div className="input-row"><label>CEP<input required maxLength={9} placeholder="00000-000" value={address.postalCode} onChange={(event) => setAddress({ ...address, postalCode: event.target.value })} /></label><label>Identificação<input required maxLength={80} value={address.label} onChange={(event) => setAddress({ ...address, label: event.target.value })} /></label></div>
              <button className="button button-outline button-wide">Salvar endereço</button>
            </form> : addresses.length ? <div className="address-options">
              {addresses.map((item) => <label className={`address-option ${selectedAddressId === item.id ? "selected" : ""}`} key={item.id}>
                <input type="radio" name="address" checked={selectedAddressId === item.id} onChange={() => setSelectedAddressId(item.id)} />
                <span><strong>{item.label}{item.defaultAddress && <small> PADRÃO</small>}</strong><span>{item.street}, {item.number} · {item.city}/{item.state}</span><span>CEP {item.postalCode}</span></span>
              </label>)}
            </div> : <p className="empty-address">Adicione um endereço para calcular o frete e continuar.</p>}
            <button className="button button-primary button-wide checkout-button" disabled={checkingOut || !selectedAddressId || creatingAddress} onClick={() => void checkout()}>
              {checkingOut ? "Calculando frete..." : "Continuar para pagamento"} {!checkingOut && <ArrowRight size={17} />}
            </button>
            <p className="checkout-disclaimer">O valor final inclui o frete de cada loja e será confirmado antes do pagamento.</p>
          </aside>
        </div>
      )}
    </section>
  );
}
