export interface MenuView {
  systemId: string;
  menuCode: string;
  parentCode: string | null;
  sourceMenuName: string;
  menuName: string;
  sourceMenuUrl: string;
  menuUrl: string;
  sortOrder: number;
  useYn: string;
  active: boolean;
  visible: boolean;
  sourceVersion: number;
  lastSyncedAt: string;
}
