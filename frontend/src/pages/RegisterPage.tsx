import { useState } from "react";
import { Link } from "react-router-dom";
import { useRegister } from "../hooks/useAuth";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { Label } from "../components/ui/label";
import { Card, CardContent, CardHeader, CardTitle } from "../components/ui/card";

export default function RegisterPage() {
  const [form, setForm] = useState({ email: "", password: "", name: "", organizationName: "" });
  const register = useRegister();

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [key]: e.target.value }));

  return (
    <div className="min-h-screen flex items-center justify-center"
         style={{ background: "var(--background)" }}>
      <Card className="w-full max-w-md"
            style={{ background: "var(--surface)", border: "1px solid var(--border)" }}>
        <CardHeader>
          <CardTitle style={{ color: "var(--fg)" }}>Criar sua conta</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={(e) => { e.preventDefault(); register.mutate(form); }}
                className="space-y-4">
            {(["name", "email", "organizationName", "password"] as const).map((field) => (
              <div key={field}>
                <Label style={{ color: "var(--fg-muted)" }}>
                  {{ name: "Nome", email: "E-mail", organizationName: "Nome da Loja", password: "Senha" }[field]}
                </Label>
                <Input
                  type={field === "password" ? "password" : field === "email" ? "email" : "text"}
                  required value={form[field]} onChange={set(field)}
                  style={{ background: "var(--surface-2)", borderColor: "var(--border)", color: "var(--fg)" }}
                />
              </div>
            ))}
            {register.isError && (
              <p style={{ color: "var(--danger)", fontSize: "0.875rem" }}>
                Erro ao criar conta. Tente outro e-mail.
              </p>
            )}
            <Button type="submit" className="w-full" disabled={register.isPending}
                    style={{ background: "var(--accent)", color: "#1d2021" }}>
              {register.isPending ? "Criando..." : "Criar Conta"}
            </Button>
            <p style={{ color: "var(--fg-muted)", textAlign: "center", fontSize: "0.875rem" }}>
              Já tem conta? <Link to="/login" style={{ color: "var(--accent)" }}>Entrar</Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
