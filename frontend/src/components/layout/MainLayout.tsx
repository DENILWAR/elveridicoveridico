import { Outlet } from 'react-router-dom'
import { Sidebar } from './Sidebar'
import { TopBar } from './TopBar'
import { CertificateAlertBanner } from '../ui/CertificateIndicator'
import { ToastProvider } from '../ui/Toast'

export default function MainLayout() {
  return (
    <ToastProvider>
      <div className="min-h-screen bg-gray-50">
        {/* Sidebar */}
        <Sidebar />

        {/* Main content area */}
        <div className="ml-64 min-h-screen flex flex-col">
          {/* Top Bar */}
          <TopBar />

          {/* Certificate Alert Banner (if needed) */}
          <CertificateAlertBanner />

          {/* Page Content */}
          <main className="flex-1 p-6">
            <Outlet />
          </main>
        </div>
      </div>
    </ToastProvider>
  )
}
