import { useEffect, useState } from "react";
import {
  ArrowUpRight,
  BookOpen,
  CalendarDays,
  Clapperboard,
  Layers3,
  Newspaper,
  Sparkles,
} from "lucide-react";

type NewsCategory = "all" | "anime" | "cards" | "manga";

const announcements = [
  {
    category: "cards",
    categoryLabel: "One Piece Card Game",
    icon: Layers3,
    title: "Starter Decks ST-37 e ST-38",
    description:
      "The Desert Princess and the Pirates e Baroque Works chegam ao calendário internacional do jogo.",
    date: "18 dez 2026",
    dateTime: "2026-12-18",
    region: "Calendário internacional em inglês",
    url: "https://en.onepiece-cardgame.com/products/st37.html",
    linkLabel: "Ver ST-37",
    secondaryUrl: "https://en.onepiece-cardgame.com/products/st38.html",
    secondaryLabel: "Ver ST-38",
  },
  {
    category: "manga",
    categoryLabel: "Mangá",
    icon: BookOpen,
    title: "Lançamento do volume 116",
    description:
      "A página oficial japonesa lista o próximo volume encadernado de ONE PIECE para dezembro.",
    date: "4 dez 2026",
    dateTime: "2026-12-04",
    region: "Data da publicação no Japão",
    url: "https://one-piece.com/comics/",
    linkLabel: "Ver página oficial",
  },
  {
    category: "cards",
    categoryLabel: "One Piece Card Game",
    icon: Layers3,
    title: "Extra Booster EB-06 — East Blue",
    description:
      "A expansão Extra Booster -East Blue- está prevista no calendário internacional do jogo.",
    date: "29 jan 2027",
    dateTime: "2027-01-29",
    region: "Calendário internacional em inglês",
    url: "https://en.onepiece-cardgame.com/products/eb06.html",
    linkLabel: "Ver produto",
  },
  {
    category: "cards",
    categoryLabel: "One Piece Card Game",
    icon: Layers3,
    title: "Booster Pack OP-19 — Come In, World",
    description:
      "A página oficial do produto informa a data prevista de lançamento da nova coleção.",
    date: "5 mar 2027",
    dateTime: "2027-03-05",
    region: "Calendário internacional em inglês",
    url: "https://en.onepiece-cardgame.com/products/op19.html",
    linkLabel: "Ver produto",
  },
  {
    category: "cards",
    categoryLabel: "One Piece Card Game",
    icon: Layers3,
    title: "Premium Extra Booster PEB-01",
    description:
      "The Drawing of Your Dreams aparece no calendário oficial de produtos do card game.",
    date: "23 abr 2027",
    dateTime: "2027-04-23",
    region: "Calendário internacional em inglês",
    url: "https://en.onepiece-cardgame.com/products/peb01.html",
    linkLabel: "Ver produto",
  },
] as const;

const filters: { id: NewsCategory; label: string }[] = [
  { id: "all", label: "Todas" },
  { id: "anime", label: "Anime" },
  { id: "cards", label: "Cartas" },
  { id: "manga", label: "Mangá" },
];

export function NewsPage() {
  const [category, setCategory] = useState<NewsCategory>("all");
  const [videoEnabled, setVideoEnabled] = useState(() => (
    typeof window !== "undefined" &&
    !window.matchMedia("(prefers-reduced-motion: reduce)").matches
  ));
  const [videoFailed, setVideoFailed] = useState(false);
  const visibleAnnouncements = announcements.filter(
    (announcement) => category === "all" || announcement.category === category,
  );

  useEffect(() => {
    const preference = window.matchMedia("(prefers-reduced-motion: reduce)");
    const updatePreference = () => setVideoEnabled(!preference.matches);
    preference.addEventListener("change", updatePreference);
    return () => preference.removeEventListener("change", updatePreference);
  }, []);

  return (
    <div className="content-page news-page">
      <header className="news-hero">
        {videoEnabled && !videoFailed && (
          <video
            className="news-hero-video"
            autoPlay
            loop
            muted
            playsInline
            preload="none"
            poster="/images/one-piece-hero.jpg"
            onError={() => setVideoFailed(true)}
            aria-hidden="true"
            tabIndex={-1}
          >
            <source src="/videos/news-hero.mp4" type="video/mp4" />
          </video>
        )}
        <div className="news-hero-copy">
          <span className="eyebrow"><Newspaper size={15} /> DIÁRIO DA GRAND LINE</span>
          <h1>Novidades no<br /><em>horizonte.</em></h1>
          <p>
            Acompanhe datas anunciadas para o anime, o One Piece Card Game e os
            novos volumes do mangá — sempre com links para as fontes oficiais.
          </p>
          <span className="news-checked"><Sparkles size={14} /> Informações verificadas em 29 de novembro de 2026</span>
        </div>
        <div className="news-hero-compass" aria-hidden="true">
          <span>N</span><span>E</span><span>S</span><span>W</span><i />
        </div>
        <div className="news-hero-stamp" aria-hidden="true">GRAND<br />LINE</div>
      </header>

      <section className="news-notice" aria-label="Nota sobre datas">
        <CalendarDays size={18} />
        <p>
          As datas podem variar por país. Para o TCG, os lançamentos abaixo vêm
          do calendário internacional em inglês; para o mangá, a data indicada
          é a publicação no Japão. Consulte distribuidores locais para datas brasileiras.
        </p>
      </section>

      <section className="news-section" aria-labelledby="news-upcoming-title">
        <div className="news-section-heading">
          <div>
            <span className="eyebrow">MAPA DE LANÇAMENTOS</span>
            <h2 id="news-upcoming-title">O que vem por aí</h2>
          </div>
          <div className="news-filters" role="group" aria-label="Filtrar novidades">
            {filters.map((filter) => (
              <button
                key={filter.id}
                type="button"
                className={category === filter.id ? "active" : ""}
                aria-pressed={category === filter.id}
                onClick={() => setCategory(filter.id)}
              >
                {filter.label}
              </button>
            ))}
          </div>
        </div>

        {category === "anime" && (
          <article className="anime-status-card">
            <div className="anime-status-icon"><Clapperboard size={22} /></div>
            <div>
              <span className="news-category">ANIME</span>
              <h3>Nova temporada: sem data oficial anunciada</h3>
              <p>
                Não encontramos um anúncio oficial com data para uma nova
                temporada. Acompanhe o portal oficial para novidades e programação.
              </p>
              <a href="https://one-piece.com/anime/" target="_blank" rel="noreferrer">
                Acompanhar notícias do anime <ArrowUpRight size={15} />
              </a>
            </div>
            <span className="news-status-pill">Aguardando anúncio</span>
          </article>
        )}

        {visibleAnnouncements.length > 0 ? (
          <div className="news-grid">
            {visibleAnnouncements.map((announcement) => {
              const Icon = announcement.icon;
              return (
                <article className="news-card" key={announcement.title}>
                  <div className="news-card-top">
                    <span className="news-icon"><Icon size={18} /></span>
                    <span className="news-category">{announcement.categoryLabel}</span>
                  </div>
                  <h3>{announcement.title}</h3>
                  <p>{announcement.description}</p>
                  <div className="news-date">
                    <CalendarDays size={16} />
                    <time dateTime={announcement.dateTime}>{announcement.date}</time>
                  </div>
                  <span className="news-region">{announcement.region}</span>
                  <div className="news-card-links">
                    <a href={announcement.url} target="_blank" rel="noreferrer">
                      {announcement.linkLabel} <ArrowUpRight size={14} />
                    </a>
                    {"secondaryUrl" in announcement && (
                      <a href={announcement.secondaryUrl} target="_blank" rel="noreferrer">
                        {announcement.secondaryLabel} <ArrowUpRight size={14} />
                      </a>
                    )}
                  </div>
                </article>
              );
            })}
          </div>
        ) : category !== "anime" ? (
          <div className="news-empty">
            Não há datas confirmadas nesta categoria no momento.
          </div>
        ) : null}
      </section>

      <footer className="news-sources">
        <span className="eyebrow">FONTES OFICIAIS</span>
        <a href="https://one-piece.com/" target="_blank" rel="noreferrer">ONE PIECE.com <ArrowUpRight size={14} /></a>
        <a href="https://en.onepiece-cardgame.com/products/" target="_blank" rel="noreferrer">One Piece Card Game <ArrowUpRight size={14} /></a>
        <span>As datas são atualizadas quando anunciadas pelas fontes.</span>
      </footer>
    </div>
  );
}
