import { useQuery } from "@tanstack/react-query";
import api from "../lib/api";

export interface SkuProfit {
  variantId: number;
  productTitle: string;
  sku: string;
  revenue: number;
  unitsSold: number;
  cmv: number;
  fees: number;
  taxes: number;
  adSpend: number;
  netProfit: number;
  marginPct: number;
}

export interface SkuPage {
  content: SkuProfit[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export function useSkus(days = 30, page = 0, size = 20, sort = "netProfit", filter = "all") {
  return useQuery<SkuPage>({
    queryKey: ["skus", days, page, size, sort, filter],
    queryFn: () =>
      api
        .get(`/api/skus/profit?days=${days}&page=${page}&size=${size}&sort=${sort}&filter=${filter}`)
        .then((r) => r.data),
    staleTime: 5 * 60 * 1000,
  });
}
