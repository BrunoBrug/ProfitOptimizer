import { useState } from "react";
import { useKpis, useChart } from "../../hooks/useProfit";
import KpiStrip from "../../components/dashboard/KpiStrip";
import ProfitChart from "../../components/dashboard/ProfitChart";

const PERIODS = [
  { label: "7d", value: 7 },
  { label: "30d", value: 30 },
  { label: "90d", value: 90 },
];

export default function DashboardPage() {
  const [days, setDays] = useState(30);
  const { data: kpis, isLoading: kpiLoading } = useKpis(days);
  const { data: chart, isLoading: chartLoading } = useChart(days);

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "1.5rem" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <h2 style={{ color: "var(--fg)", fontSize: "1.1rem", fontWeight: 600 }}>Dashboard</h2>
        <div style={{ display: "flex", gap: "0.5rem" }}>
          {PERIODS.map((p) => (
            <button
              key={p.value}
              onClick={() => setDays(p.value)}
              style={{
                padding: "0.25rem 0.75rem",
                borderRadius: 6,
                border: "1px solid var(--border)",
                background: days === p.value ? "var(--accent)" : "transparent",
                color: days === p.value ? "var(--surface-2)" : "var(--fg-muted)",
                cursor: "pointer",
                fontSize: "0.85rem",
                fontWeight: 600,
              }}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {kpiLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando KPIs...</p>
      ) : kpis ? (
        <KpiStrip data={kpis} />
      ) : null}

      {chartLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando grafico...</p>
      ) : chart && chart.length > 0 ? (
        <ProfitChart data={chart} />
      ) : null}
    </div>
  );
}
