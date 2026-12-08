import { Navigate, Route, Routes } from "react-router-dom";
import { useBootstrapAuth } from "@/hooks/useAuth";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ProtectedRoute } from "@/components/common/ProtectedRoute";
import { MainLayout } from "@/components/layout/MainLayout";
import { LoginPage } from "@/pages/auth/LoginPage";
import { HomePage } from "@/pages/home/HomePage";
import { SystemViewPage } from "@/pages/systems/SystemViewPage";
import { NewRequestPage } from "@/pages/portal/NewRequestPage";
import { MyRequestsPage } from "@/pages/portal/MyRequestsPage";
import { NoticesPage } from "@/pages/notice/NoticesPage";
import { NoticeDetailPage } from "@/pages/notice/NoticeDetailPage";
import { ProfilePage } from "@/pages/profile/ProfilePage";
import { AdminUsersPage } from "@/pages/admin/AdminUsersPage";
import { AdminPermissionsPage } from "@/pages/admin/AdminPermissionsPage";
import { AdminSystemsPage } from "@/pages/admin/AdminSystemsPage";
import { AdminApprovalsPage } from "@/pages/admin/AdminApprovalsPage";
import { AdminNoticesPage } from "@/pages/admin/AdminNoticesPage";
import { SystemIntegrationApplicationPage } from "@/pages/portal/SystemIntegrationApplicationPage";

export function AppRoutes() {
  const { initialized } = useBootstrapAuth();

  if (!initialized) {
    return <LoadingSpinner fullScreen label="세션 확인 중..." />;
  }

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<MainLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route
            path="/systems/:systemId/:menuCode"
            element={<SystemViewPage />}
          />
          <Route path="/requests/new" element={<NewRequestPage />} />
          <Route
            path="/systems/apply"
            element={<SystemIntegrationApplicationPage />}
          />
          <Route path="/requests/me" element={<MyRequestsPage />} />
          <Route path="/notices" element={<NoticesPage />} />
          <Route path="/notices/:noticeId" element={<NoticeDetailPage />} />
          <Route path="/profile" element={<ProfilePage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute adminOnly />}>
        <Route element={<MainLayout />}>
          <Route path="/admin/users" element={<AdminUsersPage />} />
          <Route path="/admin/permissions" element={<AdminPermissionsPage />} />
          <Route path="/admin/systems" element={<AdminSystemsPage />} />
          <Route path="/admin/requests" element={<AdminApprovalsPage />} />
          <Route path="/admin/notices" element={<AdminNoticesPage />} />
          <Route
            path="/admin/system-applications"
            element={
              <Navigate to="/admin/requests?tab=integration" replace />
            }
          />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
