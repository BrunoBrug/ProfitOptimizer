import { useQuery } from "@tanstack/react-query";
import api from "../lib/api";

export interface KpiData {
  netProfit: number;
  netProfitDeltaPct: number;
  avgMargin: number;
  avgMarginDeltaPp: number;
  adSpend: number;
  realRoas: number;
  skuCount: number;
  skusWithNegativeProfit: number;
}

export interface ChartPoint {
  day: string;
  netProfit: number;
  adSpend: number;
}

export function useKpis(days = 30) {
  return useQuery<KpiData>({
    queryKey: ["kpis", days],
    queryFn: () => api.get(`/api/dashboard/kpis?days=${days}`).then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}

export function useChart(days = 30) {
  return useQuery<ChartPoint[]>({
    queryKey: ["chart", days],
    queryFn: () => api.get(`/api/dashboard/chart?days=${days}`).then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}
