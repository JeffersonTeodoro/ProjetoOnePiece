import { useEffect, useState } from "react";
import { ArrowRight, Box, Clock3, CreditCard, ExternalLink, PackageCheck } from "lucide-react";
import { Link, useParams } from "react-router-dom";
import { api, formatCurrency } from "../api/client";
import type { ApiPage, Order, PaymentResponse } from "../api/types";
import { EmptyState, ErrorState, LoadingState } from "../components/Feedback";

export function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  useEffect(() => {
    api.get<ApiPage<Order>>("/orders/me?page=0&size=50")
      .then((response) => setOrders(response.content))
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Não foi possível carregar pedidos."))
      .finally(() => setLoading(false));
  }, []);
  if (loading) return <LoadingState label="Buscando seus pedidos..." />;
  return <section className="content-page">
    <div className="page-title"><div><span className="eyebrow">SUA JORNADA</span><h1>Meus pedidos</h1></div></div>
    {error ? <ErrorState message={error} /> : orders.length ? <div className="orders-list">
      {orders.map((order) => <Link className="order-card" to={`/orders/${order.id}`} key={order.id}>
        <div className="order-icon"><PackageCheck size={21} /></div>
        <div className="order-main"><span className="eyebrow">PEDIDO {order.id.slice(0, 8).toUpperCase()}</span><strong>{order.sellerOrders.flatMap((seller) => seller.items).map((item) => item.cardName).slice(0, 2).join(", ") || "Pedido One Piece TCG"}</strong><span>{new Date(order.createdAt).toLocaleDateString("pt-BR")} · {order.sellerOrders.length} {order.sellerOrders.length === 1 ? "loja" : "lojas"}</span></div>
        <span className={`status-pill status-${order.status.toLowerCase()}`}>{order.status.replaceAll("_", " ")}</span>
        <strong className="order-total">{formatCurrency(order.grandTotal, order.currency)}</strong><ArrowRight size={17} />
      </Link>)}
    </div> : <EmptyState title="Ainda não há pedidos." text="Quando encontrar seu próximo tesouro, ele aparecerá aqui." />}
  </section>;
}

export function OrderPage() {
  const { id } = useParams();
  const [order, setOrder] = useState<Order | null>(null);
  const [payment, setPayment] = useState<PaymentResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [paying, setPaying] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!id) return;
    api.get<Order>(`/orders/${id}`)
      .then(setOrder)
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Não foi possível carregar o pedido."))
      .finally(() => setLoading(false));
  }, [id]);

  async function startPayment() {
    if (!id) return;
    setPaying(true);
    setError("");
    try {
      const response = await api.post<PaymentResponse>(`/orders/${id}/payment`, { idempotencyKey: `payment:${id}` });
      setPayment(response);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Não foi possível iniciar o pagamento.");
    } finally {
      setPaying(false);
    }
  }

  if (loading) return <LoadingState label="Abrindo seu pedido..." />;
  if (!order) return <section className="content-page"><ErrorState message={error || "Pedido não encontrado."} /><Link className="back-link" to="/orders">Ver meus pedidos</Link></section>;

  return <section className="content-page">
    <Link className="back-link" to="/orders"><ArrowRight className="back-arrow" size={16} /> Meus pedidos</Link>
    <div className="order-detail-heading">
      <div><span className="eyebrow">PEDIDO {order.id.slice(0, 8).toUpperCase()}</span><h1>Seu pedido está a caminho.</h1><p>Criado em {new Date(order.createdAt).toLocaleString("pt-BR")}</p></div>
      <span className={`status-pill status-${order.status.toLowerCase()}`}>{order.status.replaceAll("_", " ")}</span>
    </div>
    {error && <ErrorState message={error} />}
    <div className="order-detail-layout">
      <div className="order-sellers">
        {order.sellerOrders.map((seller) => <article className="seller-order-card" key={seller.id}>
          <div className="seller-order-title"><span className="order-icon"><Box size={19} /></span><div><span className="eyebrow">ENVIADO POR</span><h2>{seller.storeName}</h2></div><span className={`status-pill status-${seller.status.toLowerCase()}`}>{seller.status.replaceAll("_", " ")}</span></div>
          {seller.items.map((item) => <div className="order-line" key={item.listingId}><div><strong>{item.cardName}</strong><span>{item.editionCode} · {item.collectorNumber} · Qtd. {item.quantity}</span></div><strong>{formatCurrency(item.lineTotal, order.currency)}</strong></div>)}
          <div className="seller-shipping"><span><PackageCheck size={15} /> {seller.shippingServiceName || "Entrega da loja"}{seller.estimatedDeliveryDays !== null && ` · até ${seller.estimatedDeliveryDays} dias`}</span><strong>{formatCurrency(seller.shippingAmount, order.currency)}</strong></div>
        </article>)}
      </div>
      <aside className="checkout-panel order-summary">
        <span className="eyebrow">RESUMO</span><h2>Pagamento</h2>
        <div className="checkout-total"><span>Produtos</span><strong>{formatCurrency(order.itemsSubtotal, order.currency)}</strong></div>
        <div className="checkout-total"><span>Frete</span><strong>{formatCurrency(order.shippingTotal, order.currency)}</strong></div>
        <div className="checkout-total total-emphasis"><span>Total</span><strong>{formatCurrency(order.grandTotal, order.currency)}</strong></div>
        {order.status === "PENDING_PAYMENT" && !payment && <button className="button button-primary button-wide checkout-button" disabled={paying} onClick={() => void startPayment()}>{paying ? "Preparando pagamento..." : "Pagar com segurança"} {!paying && <CreditCard size={17} />}</button>}
        {payment && <div className="payment-links"><span className="eyebrow">PAGAMENTO POR LOJA</span>{payment.sellerPayments.map((item) => <div key={item.sellerOrderId} className="payment-link-row"><span>{formatCurrency(item.amount, item.currency)}</span>{item.checkoutUrl ? <a className="button button-dark" href={item.checkoutUrl} target="_blank" rel="noreferrer">Abrir checkout <ExternalLink size={15} /></a> : <span className="status-pill">{item.status}</span>}</div>)}</div>}
        {order.status !== "PENDING_PAYMENT" && <div className="shipping-note"><Clock3 size={16} /> O status do pedido será atualizado após a confirmação do pagamento.</div>}
      </aside>
    </div>
  </section>;
}
