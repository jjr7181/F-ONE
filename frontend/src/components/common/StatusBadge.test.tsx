import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { StatusBadge } from "@/components/common/StatusBadge";

describe("StatusBadge", () => {
  it("renders the Korean label for each request status", () => {
    render(<StatusBadge status="PENDING" />);
    expect(screen.getByText("승인 대기")).toBeInTheDocument();
  });

  it("renders 반려 label for REJECTED status", () => {
    render(<StatusBadge status="REJECTED" />);
    expect(screen.getByText("반려")).toBeInTheDocument();
  });

  it("renders 권한 회수 label for REVOKED status", () => {
    render(<StatusBadge status="REVOKED" />);
    expect(screen.getByText("권한 회수")).toBeInTheDocument();
  });
});
