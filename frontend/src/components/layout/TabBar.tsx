import { NavLink } from "react-router-dom";

const TABS = [
  { to: "/dashboard", label: "Dashboard" },
  { to: "/dashboard/sku", label: "Lucro por SKU" },
  { to: "/dashboard/insights", label: "Insights IA" },
  { to: "/dashboard/settings", label: "Configurações" },
];

export default function TabBar() {
  return (
    <nav style={{
      background: "var(--background)", borderBottom: "1px solid var(--border)",
      display: "flex", padding: "0 1.5rem",
    }}>
      {TABS.map(({ to, label }) => (
        <NavLink key={to} to={to} end={to === "/dashboard"}
          style={({ isActive }) => ({
            padding: "0.6rem 1rem",
            fontSize: "0.85rem",
            color: isActive ? "var(--fg)" : "var(--fg-muted)",
            borderBottom: isActive ? "2px solid var(--accent)" : "2px solid transparent",
            textDecoration: "none",
            transition: "color 0.15s",
          })}>
          {label}
        </NavLink>
      ))}
    </nav>
  );
}
