import { render, screen } from "@testing-library/react";
import ForgotPasswordPage from "@/app/(auth)/forgot-password/page";

vi.mock("next/navigation", () => ({
  useSearchParams: () => new URLSearchParams(),
}));

describe("forgot password page", () => {
  afterEach(() => vi.restoreAllMocks());

  it("warns before submitting when e-mail isn't set up on the server", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ mode: "OPEN", emailAvailable: false }), { status: 200 }),
    );
    render(<ForgotPasswordPage />);
    expect(await screen.findByRole("alert")).toHaveTextContent(/E-mail isn't set up on this server yet/);
    expect(screen.getByRole("button", { name: "Send reset link" })).toBeInTheDocument();
  });

  it("shows no warning when e-mail is set up", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ mode: "OPEN", emailAvailable: true }), { status: 200 }),
    );
    render(<ForgotPasswordPage />);
    expect(await screen.findByRole("button", { name: "Send reset link" })).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
