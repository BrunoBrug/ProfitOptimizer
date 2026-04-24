import { Navigate, Outlet } from "react-router-dom";
import { isAuthenticated } from "../../hooks/useAuth";
import TopNav from "./TopNav";
import TabBar from "./TabBar";

export default function DashboardLayout() {
  if (!isAuthenticated()) return <Navigate to="/login" replace />;

  return (
    <div style={{ minHeight: "100vh", background: "var(--background)" }}>
      <TopNav alertCount={3} />
      <TabBar />
      <main style={{ padding: "1.5rem" }}>
        <Outlet />
      </main>
    </div>
  );
}
