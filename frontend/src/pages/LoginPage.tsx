import { useState } from "react";
import { Link } from "react-router-dom";
import { useLogin } from "../hooks/useAuth";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { Label } from "../components/ui/label";
import { Card, CardContent, CardHeader, CardTitle } from "../components/ui/card";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const login = useLogin();

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    login.mutate({ email, password });
  }

  return (
    <div className="min-h-screen flex items-center justify-center"
         style={{ background: "var(--background)" }}>
      <Card className="w-full max-w-md"
            style={{ background: "var(--surface)", border: "1px solid var(--border)" }}>
        <CardHeader>
          <CardTitle style={{ color: "var(--fg)" }}>
            <span style={{ color: "var(--accent)" }}>Profit</span>Optimizer
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <Label style={{ color: "var(--fg-muted)" }}>E-mail</Label>
              <Input
                type="email" required value={email}
                onChange={(e) => setEmail(e.target.value)}
                style={{ background: "var(--surface-2)", borderColor: "var(--border)", color: "var(--fg)" }}
              />
            </div>
            <div>
              <Label style={{ color: "var(--fg-muted)" }}>Senha</Label>
              <Input
                type="password" required value={password}
                onChange={(e) => setPassword(e.target.value)}
                style={{ background: "var(--surface-2)", borderColor: "var(--border)", color: "var(--fg)" }}
              />
            </div>
            {login.isError && (
              <p style={{ color: "var(--danger)", fontSize: "0.875rem" }}>
                Credenciais inválidas
              </p>
            )}
            <Button type="submit" className="w-full" disabled={login.isPending}
                    style={{ background: "var(--accent)", color: "#1d2021" }}>
              {login.isPending ? "Entrando..." : "Entrar"}
            </Button>
            <p style={{ color: "var(--fg-muted)", textAlign: "center", fontSize: "0.875rem" }}>
              Sem conta? <Link to="/register" style={{ color: "var(--accent)" }}>Criar conta</Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
