import { QueryClient } from "@tanstack/react-query";
import { describe, expect, it, vi } from "vitest";
import { prefetchForRoute, STALE } from "@/hooks/queries";

describe("query cache tiers", () => {
  it("keeps reference data fresh longest and live wealth shortest", () => {
    expect(STALE.reference).toBeGreaterThan(STALE.medium);
    expect(STALE.medium).toBeGreaterThan(STALE.live);
    expect(STALE.live).toBeLessThan(60_000); // polled views still refresh every minute
  });

  it("prefetching a route warms its queries once, not on every hover", async () => {
    const qc = new QueryClient();
    const spy = vi.spyOn(qc, "prefetchQuery");
    prefetchForRoute(qc, "/accounts");
    prefetchForRoute(qc, "/unknown-route");
    expect(spy).toHaveBeenCalledTimes(1);
    expect(spy.mock.calls[0][0].queryKey).toEqual(["accounts"]);
  });

  it("investments prefetch warms portfolio and holdings", () => {
    const qc = new QueryClient();
    const spy = vi.spyOn(qc, "prefetchQuery");
    prefetchForRoute(qc, "/investments");
    expect(spy.mock.calls.map((c) => c[0].queryKey)).toEqual([["portfolio", "SELF"], ["holdings"]]);
  });
});
