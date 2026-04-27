import { useLogout } from "../../hooks/useAuth";

interface TopNavProps { alertCount?: number; }

export default function TopNav({ alertCount = 0 }: TopNavProps) {
  const logout = useLogout();
  const name = localStorage.getItem("name") ?? "Usuário";

  return (
    <header style={{
      background: "var(--surface-2)", borderBottom: "1px solid var(--border)",
      padding: "0 1.5rem", height: "52px",
      display: "flex", alignItems: "center", gap: "1rem",
      position: "sticky", top: 0, zIndex: 50,
    }}>
      <div style={{ display: "flex", alignItems: "center", gap: "0.5rem" }}>
        <div style={{
          width: 24, height: 24, background: "var(--accent)",
          borderRadius: 6, flexShrink: 0,
        }} />
        <span style={{ fontWeight: 700, color: "var(--fg)", fontSize: "0.95rem" }}>
          <span style={{ color: "var(--accent)" }}>Profit</span>Optimizer
        </span>
      </div>

      <div style={{ flex: 1 }} />

      {alertCount > 0 && (
        <span style={{
          fontSize: "0.75rem", color: "var(--danger)",
          background: "#fb493420", padding: "2px 10px",
          borderRadius: 999, border: "1px solid #fb493440", fontWeight: 600,
        }}>
          ⚠ {alertCount} alertas
        </span>
      )}

      <button onClick={logout} style={{
        background: "none", border: "none", cursor: "pointer",
        color: "var(--fg-muted)", fontSize: "0.85rem",
      }}>
        {name} · Sair
      </button>
    </header>
  );
}
