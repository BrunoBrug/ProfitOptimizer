import { useState } from "react";
import { useSkus } from "../../hooks/useSkus";

function formatBRL(value: number) {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
}

export default function SkuPage() {
  const [page, setPage] = useState(0);
  const [filter, setFilter] = useState("all");
  const { data, isLoading } = useSkus(30, page, 20, "netProfit", filter);

  const filters = [
    { label: "Todos", value: "all" },
    { label: "Lucro", value: "profitable" },
    { label: "Prejuizo", value: "loss" },
  ];

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "1rem" }}>
      <div style={{ display: "flex", gap: "0.5rem", flexWrap: "wrap" }}>
        {filters.map((f) => (
          <button
            key={f.value}
            onClick={() => { setFilter(f.value); setPage(0); }}
            style={{
              padding: "0.25rem 0.75rem", borderRadius: 6,
              border: "1px solid var(--border)",
              background: filter === f.value ? "var(--accent)" : "transparent",
              color: filter === f.value ? "var(--surface-2)" : "var(--fg-muted)",
              cursor: "pointer", fontSize: "0.85rem", fontWeight: 600,
            }}
          >{f.label}</button>
        ))}
      </div>

      {isLoading ? (
        <p style={{ color: "var(--fg-muted)" }}>Carregando SKUs...</p>
      ) : (
        <div style={{ overflowX: "auto" }}>
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: "0.875rem" }}>
            <thead>
              <tr style={{ borderBottom: "1px solid var(--border)" }}>
                {["Produto", "SKU", "Receita", "CMV", "Taxas", "Ads", "Lucro Real", "Margem %"].map((h) => (
                  <th key={h} style={{ padding: "0.5rem 0.75rem", textAlign: "right",
                    color: "var(--fg-muted)", fontWeight: 600 }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {data?.content.map((sku) => (
                <tr
                  key={sku.variantId}
                  style={{
                    borderBottom: "1px solid var(--border)",
                    background: sku.netProfit < 0 ? "#fb493415" : "transparent",
                  }}
                >
                  <td style={{ padding: "0.5rem 0.75rem", color: "var(--fg)" }}>{sku.productTitle}</td>
                  <td style={{ padding: "0.5rem 0.75rem", color: "var(--fg-muted)", fontFamily: "monospace" }}>{sku.sku}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right" }}>{formatBRL(sku.revenue)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.cmv)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.fees + sku.taxes)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", color: "var(--fg-muted)" }}>{formatBRL(sku.adSpend)}</td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right", fontWeight: 700,
                    color: sku.netProfit >= 0 ? "var(--accent)" : "var(--danger)" }}>
                    {formatBRL(sku.netProfit)}
                  </td>
                  <td style={{ padding: "0.5rem 0.75rem", textAlign: "right",
                    color: sku.marginPct >= 0 ? "var(--accent)" : "var(--danger)" }}>
                    {sku.marginPct?.toFixed(1)}%
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div style={{ display: "flex", gap: "0.5rem", justifyContent: "center" }}>
          <button disabled={page === 0} onClick={() => setPage(p => p - 1)}
            style={{ padding: "0.25rem 0.75rem", cursor: "pointer" }}>Anterior</button>
          <span style={{ color: "var(--fg-muted)", alignSelf: "center" }}>
            {page + 1} / {data.totalPages}
          </span>
          <button disabled={page >= data.totalPages - 1} onClick={() => setPage(p => p + 1)}
            style={{ padding: "0.25rem 0.75rem", cursor: "pointer" }}>Proxima</button>
        </div>
      )}
    </div>
  );
}
