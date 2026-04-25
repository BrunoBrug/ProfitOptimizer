import {
  Bar, Line, XAxis, YAxis, CartesianGrid,
  Tooltip, Legend, ResponsiveContainer, ComposedChart,
} from "recharts";
import type { ChartPoint } from "../../hooks/useProfit";

function formatDay(day: unknown) {
  if (typeof day !== "string") return String(day);
  return new Date(day).toLocaleDateString("pt-BR", { day: "2-digit", month: "2-digit" });
}

function formatBRL(value: unknown) {
  if (typeof value !== "number") return String(value);
  return `R$ ${value.toFixed(0)}`;
}

export default function ProfitChart({ data }: { data: ChartPoint[] }) {
  return (
    <div style={{
      background: "var(--surface)", border: "1px solid var(--border)",
      borderRadius: 8, padding: "1rem",
    }}>
      <p style={{ color: "var(--fg-muted)", fontSize: "0.8rem", marginBottom: "0.75rem" }}>
        Evolucao -- Lucro Liquido vs Gasto Ads
      </p>
      <ResponsiveContainer width="100%" height={300}>
        <ComposedChart data={data}>
          <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
          <XAxis dataKey="day" tickFormatter={formatDay} tick={{ fill: "var(--fg-muted)", fontSize: 11 }} />
          <YAxis tickFormatter={formatBRL} tick={{ fill: "var(--fg-muted)", fontSize: 11 }} />
          <Tooltip
            formatter={(value, name) => [formatBRL(value), name]}
            labelFormatter={formatDay}
            contentStyle={{ background: "var(--surface-2)", border: "1px solid var(--border)" }}
          />
          <Legend />
          <Bar dataKey="netProfit" name="Lucro Liquido" fill="var(--accent)" radius={[2, 2, 0, 0]} />
          <Line dataKey="adSpend" name="Gasto Ads" stroke="var(--danger)" dot={false} strokeWidth={2} />
        </ComposedChart>
      </ResponsiveContainer>
    </div>
  );
}
