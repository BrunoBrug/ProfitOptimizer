import type { KpiData } from "../../hooks/useProfit";

function formatBRL(value: number) {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
}

function Delta({ value, unit = "%" }: { value: number; unit?: string }) {
  const positive = value >= 0;
  const color = positive ? "var(--accent)" : "var(--danger)";
  return (
    <span style={{ color, fontSize: "0.8rem", fontWeight: 600 }}>
      {positive ? "▲" : "▼"} {Math.abs(value).toFixed(1)}{unit}
    </span>
  );
}

function KpiCard({
  label, value, delta, deltaUnit, accent,
}: {
  label: string; value: string; delta?: number; deltaUnit?: string; accent?: string;
}) {
  return (
    <div style={{
      background: "var(--surface)", border: "1px solid var(--border)",
      borderRadius: 8, padding: "1rem 1.25rem", flex: 1, minWidth: 160,
    }}>
      <p style={{ color: "var(--fg-muted)", fontSize: "0.75rem", marginBottom: 4 }}>{label}</p>
      <p style={{ color: accent ?? "var(--fg)", fontSize: "1.4rem", fontWeight: 700 }}>{value}</p>
      {delta !== undefined && <Delta value={delta} unit={deltaUnit} />}
    </div>
  );
}

export default function KpiStrip({ data }: { data: KpiData }) {
  return (
    <div style={{ display: "flex", gap: "1rem", flexWrap: "wrap" }}>
      <KpiCard
        label="Lucro Liquido (periodo)"
        value={formatBRL(data.netProfit)}
        delta={data.netProfitDeltaPct}
        accent="var(--accent)"
      />
      <KpiCard
        label="Margem Media"
        value={`${data.avgMargin.toFixed(1)}%`}
        delta={data.avgMarginDeltaPp}
        deltaUnit="pp"
        accent="var(--warning)"
      />
      <KpiCard
        label="Gasto Ads"
        value={formatBRL(data.adSpend)}
        delta={data.realRoas}
        deltaUnit="x ROAS"
      />
      <KpiCard
        label="SKUs Monitorados"
        value={String(data.skuCount)}
        delta={data.skusWithNegativeProfit > 0 ? -data.skusWithNegativeProfit : undefined}
        deltaUnit=" prejuizo"
      />
    </div>
  );
}
