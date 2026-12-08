import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Pagination } from "@/components/common/Pagination";

describe("Pagination", () => {
  it("renders nothing when there is only one page", () => {
    const { container } = render(
      <Pagination page={0} totalPages={1} onPageChange={vi.fn()} />,
    );
    expect(container).toBeEmptyDOMElement();
  });

  it("disables the previous button on the first page", () => {
    render(<Pagination page={0} totalPages={3} onPageChange={vi.fn()} />);
    expect(screen.getByLabelText("이전 페이지")).toBeDisabled();
    expect(screen.getByLabelText("다음 페이지")).toBeEnabled();
  });

  it("disables the next button on the last page", () => {
    render(<Pagination page={2} totalPages={3} onPageChange={vi.fn()} />);
    expect(screen.getByLabelText("다음 페이지")).toBeDisabled();
  });

  it("calls onPageChange with the next page index", async () => {
    const onPageChange = vi.fn();
    const user = userEvent.setup();
    render(<Pagination page={0} totalPages={3} onPageChange={onPageChange} />);
    await user.click(screen.getByLabelText("다음 페이지"));
    expect(onPageChange).toHaveBeenCalledWith(1);
  });
});
