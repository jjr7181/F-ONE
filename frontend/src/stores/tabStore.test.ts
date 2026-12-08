import { beforeEach, describe, expect, it } from "vitest";
import { MAX_TABS, useTabStore } from "@/stores/tabStore";

describe("tabStore", () => {
  beforeEach(() => {
    sessionStorage.clear();
    useTabStore.getState().reset();
    useTabStore.getState().restore("u1");
  });

  it("같은 메뉴는 새 탭을 만들지 않고, 최대 탭 수를 넘기면 거절한다", () => {
    const { openTab } = useTabStore.getState();
    expect(openTab("A", "M1")).toBe("opened");
    expect(openTab("A", "M1")).toBe("exists");
    for (let i = 2; i <= MAX_TABS; i++) openTab("A", `M${i}`);
    expect(useTabStore.getState().tabs).toHaveLength(MAX_TABS);
    expect(openTab("B", "X")).toBe("limit");
  });

  it("재연결하면 해당 탭의 reloadToken만 증가한다", () => {
    const { openTab, reconnectTab } = useTabStore.getState();
    openTab("A", "M1");
    openTab("A", "M2");
    reconnectTab("A:M1");
    const [first, second] = useTabStore.getState().tabs;
    expect(first.reloadToken).toBe(1);
    expect(second.reloadToken).toBe(0);
  });

  it("일괄 닫기는 유지할 탭을 남기거나 저장된 탭을 모두 비운다", () => {
    const { openTab, closeTabsExcept, closeAllTabs } = useTabStore.getState();
    openTab("A", "M1");
    openTab("A", "M2");
    openTab("B", "M1");

    closeTabsExcept("A:M2");
    expect(useTabStore.getState().tabs.map((tab) => tab.key)).toEqual(["A:M2"]);
    expect(sessionStorage.getItem("f-one:open-tabs:u1")).toBe(
      JSON.stringify([{ systemId: "A", menuCode: "M2" }]),
    );

    closeAllTabs();
    expect(useTabStore.getState().tabs).toEqual([]);
    expect(sessionStorage.getItem("f-one:open-tabs:u1")).toBe("[]");
  });

  it("탭 목록만 사용자별로 복원하고, 로그아웃(reset) 시 저장값까지 지운다", () => {
    const { openTab, closeTab } = useTabStore.getState();
    openTab("A", "M1");
    openTab("A", "M2");
    closeTab("A:M1");
    expect(sessionStorage.getItem("f-one:open-tabs:u1")).toBe(
      JSON.stringify([{ systemId: "A", menuCode: "M2" }]),
    );

    useTabStore.setState({ userId: null, tabs: [] });
    useTabStore.getState().restore("u1");
    expect(useTabStore.getState().tabs.map((tab) => tab.key)).toEqual(["A:M2"]);

    useTabStore.getState().restore("u2");
    expect(useTabStore.getState().tabs).toEqual([]);

    useTabStore.getState().restore("u1");
    useTabStore.getState().reset();
    expect(useTabStore.getState().tabs).toEqual([]);
    expect(sessionStorage.getItem("f-one:open-tabs:u1")).toBeNull();
  });
});
