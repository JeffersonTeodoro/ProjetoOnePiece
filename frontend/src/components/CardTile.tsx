import { ArrowUpRight, Sparkles } from "lucide-react";
import { Link } from "react-router-dom";
import type { Card } from "../api/types";

export function CardTile({ card }: { card: Card }) {
  const printing = card.printings.find((item) => item.alternateArt && item.imageUrl)
    ?? card.printings.find((item) => item.imageUrl)
    ?? card.printings[0];
  return (
    <Link className="card-tile" to={`/cards/${card.id}`}>
      <div className="card-art">
        {printing?.imageUrl ? (
          <img src={printing.imageUrl} alt={card.name} loading="lazy" />
        ) : (
          <div className="art-placeholder"><span>ONE PIECE</span><Sparkles size={30} /><strong>{card.cardCode}</strong></div>
        )}
        {printing?.alternateArt && <span className="art-badge">ALT ART</span>}
        <span className="art-arrow"><ArrowUpRight size={18} /></span>
      </div>
      <div className="card-meta">
        <div className="card-title-row"><h3>{card.name}</h3><span className="rarity-tag">{card.rarity || "TCG"}</span></div>
        <p>{card.cardCode} <span>·</span> {card.characterName || printing?.editionCode || "One Piece TCG"}</p>
        <div className="card-bottom"><span>{printing?.editionName || printing?.editionCode || "Impressão oficial"}</span><span className="view-link">Detalhes</span></div>
      </div>
    </Link>
  );
}
