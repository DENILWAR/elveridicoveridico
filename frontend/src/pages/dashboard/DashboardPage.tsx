import { motion } from 'framer-motion'
import {
  FileText,
  TrendingUp,
  Clock,
  AlertTriangle,
  Plus,
  ArrowRight,
  CheckCircle2,
  XCircle,
  Send
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Card, KpiCard } from '@/components/ui/Card'
import { StatusBadge, type InvoiceStatusType } from '@/components/ui/Badge'
import { useInvoiceStore } from '@/stores/invoiceStore'
import { useCertificateStore } from '@/stores/certificateStore'
import { useAuthStore } from '@/stores/authStore'

// Mock data for demonstration
const mockStats = {
  thisMonth: {
    count: 23,
    amount: 45780.50,
    trend: 12.5,
  },
  pending: {
    count: 5,
    amount: 8420.00,
  },
  overdue: {
    count: 2,
    amount: 3200.00,
  },
}

const mockRecentActivity = [
  {
    id: '1',
    type: 'created' as const,
    invoiceNumber: 'A-2024-0023',
    customerName: 'Empresa Ejemplo S.L.',
    amount: 1250.00,
    timestamp: new Date(Date.now() - 1000 * 60 * 30), // 30 min ago
  },
  {
    id: '2',
    type: 'signed' as const,
    invoiceNumber: 'A-2024-0022',
    customerName: 'Cliente Demo S.A.',
    amount: 3400.50,
    timestamp: new Date(Date.now() - 1000 * 60 * 60 * 2), // 2 hours ago
  },
  {
    id: '3',
    type: 'sent' as const,
    invoiceNumber: 'A-2024-0021',
    customerName: 'Servicios Tech S.L.',
    amount: 890.00,
    timestamp: new Date(Date.now() - 1000 * 60 * 60 * 5), // 5 hours ago
  },
  {
    id: '4',
    type: 'error' as const,
    invoiceNumber: 'A-2024-0020',
    customerName: 'Prueba Corp.',
    amount: 2100.00,
    timestamp: new Date(Date.now() - 1000 * 60 * 60 * 24), // 1 day ago
    error: 'Error de conexión con AEAT',
  },
]

const mockPendingInvoices = [
  {
    id: '1',
    number: 'A-2024-0019',
    customerName: 'Global Services S.L.',
    amount: 4500.00,
    status: 'BORRADOR' as InvoiceStatusType,
    dueDate: new Date(Date.now() + 1000 * 60 * 60 * 24 * 7),
  },
  {
    id: '2',
    number: 'A-2024-0018',
    customerName: 'Tech Solutions S.A.',
    amount: 2300.00,
    status: 'FIRMADA' as InvoiceStatusType,
    dueDate: new Date(Date.now() + 1000 * 60 * 60 * 24 * 3),
  },
  {
    id: '3',
    number: 'A-2024-0017',
    customerName: 'Consulting Pro S.L.',
    amount: 1620.00,
    status: 'ANULADA' as InvoiceStatusType,
    dueDate: new Date(Date.now() - 1000 * 60 * 60 * 24 * 2),
  },
]

function formatCurrency(amount: number): string {
  return new Intl.NumberFormat('es-ES', {
    style: 'currency',
    currency: 'EUR',
  }).format(amount)
}

function formatRelativeTime(date: Date): string {
  const now = new Date()
  const diffMs = now.getTime() - date.getTime()
  const diffMins = Math.floor(diffMs / (1000 * 60))
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60))
  const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24))

  if (diffMins < 60) {
    return `Hace ${diffMins} minutos`
  } else if (diffHours < 24) {
    return `Hace ${diffHours} horas`
  } else {
    return `Hace ${diffDays} días`
  }
}

function getActivityIcon(type: string) {
  switch (type) {
    case 'created':
      return <FileText className="w-4 h-4 text-primary-600" />
    case 'signed':
      return <CheckCircle2 className="w-4 h-4 text-success-500" />
    case 'sent':
      return <Send className="w-4 h-4 text-blue-500" />
    case 'error':
      return <XCircle className="w-4 h-4 text-danger-500" />
    default:
      return <FileText className="w-4 h-4 text-gray-400" />
  }
}

function getActivityText(type: string): string {
  switch (type) {
    case 'created':
      return 'Factura creada'
    case 'signed':
      return 'Factura firmada'
    case 'sent':
      return 'Factura enviada'
    case 'error':
      return 'Error en factura'
    default:
      return 'Actividad'
  }
}

export default function DashboardPage() {
  const { user } = useAuthStore()
  const { status: certStatus, daysUntilExpiry } = useCertificateStore()

  const containerVariants = {
    hidden: { opacity: 0 },
    visible: {
      opacity: 1,
      transition: {
        staggerChildren: 0.1,
      },
    },
  }

  const itemVariants = {
    hidden: { opacity: 0, y: 20 },
    visible: { opacity: 1, y: 0 },
  }

  return (
    <motion.div
      variants={containerVariants}
      initial="hidden"
      animate="visible"
      className="space-y-6"
    >
      {/* Header */}
      <motion.div variants={itemVariants} className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">
            Buenos días, {user?.name?.split(' ')[0] || 'Usuario'}
          </h1>
          <p className="text-gray-500 mt-1">
            Aquí tienes un resumen de tu actividad de facturación
          </p>
        </div>
      </motion.div>

      {/* Hero Action - Nueva Factura */}
      <motion.div variants={itemVariants}>
        <Link to="/invoices/new">
          <Card className="bg-gradient-to-r from-primary-600 to-primary-700 text-white p-6 hover:from-primary-700 hover:to-primary-800 transition-all cursor-pointer group">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-4">
                <div className="p-3 bg-white/20 rounded-xl">
                  <Plus className="w-8 h-8" />
                </div>
                <div>
                  <h2 className="text-xl font-semibold">Nueva Factura</h2>
                  <p className="text-primary-100">
                    Crea y firma una factura en segundos
                  </p>
                </div>
              </div>
              <ArrowRight className="w-6 h-6 transform group-hover:translate-x-2 transition-transform" />
            </div>
          </Card>
        </Link>
      </motion.div>

      {/* KPI Cards - Level 1: Lo esencial */}
      <motion.div variants={itemVariants}>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <KpiCard
            title="Facturado este mes"
            value={formatCurrency(mockStats.thisMonth.amount)}
            subtitle={`${mockStats.thisMonth.count} facturas`}
            trend={{
              value: mockStats.thisMonth.trend,
              direction: 'up',
              label: 'vs. mes anterior',
            }}
            icon={<TrendingUp className="w-5 h-5" />}
          />
          <KpiCard
            title="Pendiente de cobro"
            value={formatCurrency(mockStats.pending.amount)}
            subtitle={`${mockStats.pending.count} facturas`}
            icon={<Clock className="w-5 h-5" />}
          />
          <KpiCard
            title="Vencidas"
            value={formatCurrency(mockStats.overdue.amount)}
            subtitle={`${mockStats.overdue.count} facturas`}
            icon={<AlertTriangle className="w-5 h-5" />}
            variant={mockStats.overdue.count > 0 ? 'danger' : 'default'}
          />
        </div>
      </motion.div>

      {/* Certificate Warning */}
      {certStatus === 'EXPIRING_SOON' && (
        <motion.div variants={itemVariants}>
          <Card className="bg-warning-50 border-warning-200 p-4">
            <div className="flex items-start gap-3">
              <AlertTriangle className="w-5 h-5 text-warning-600 mt-0.5" />
              <div className="flex-1">
                <h3 className="font-medium text-warning-900">
                  Tu certificado digital caduca pronto
                </h3>
                <p className="text-sm text-warning-700 mt-1">
                  Quedan {daysUntilExpiry} días. Renuévalo antes para evitar interrupciones.
                </p>
              </div>
              <Link to="/settings/certificate">
                <Button variant="secondary" size="sm">
                  Renovar
                </Button>
              </Link>
            </div>
          </Card>
        </motion.div>
      )}

      {/* Two Column Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Facturas que requieren acción */}
        <motion.div variants={itemVariants}>
          <Card>
            <div className="p-4 border-b border-gray-100">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-gray-900">
                  Requieren acción
                </h2>
                <Link
                  to="/invoices?filter=pending"
                  className="text-sm text-primary-600 hover:text-primary-700"
                >
                  Ver todas
                </Link>
              </div>
            </div>
            <div className="divide-y divide-gray-100">
              {mockPendingInvoices.map((invoice) => (
                <Link
                  key={invoice.id}
                  to={`/invoices/${invoice.id}`}
                  className="flex items-center justify-between p-4 hover:bg-gray-50 transition-colors"
                >
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-gray-900">
                        {invoice.number}
                      </span>
                      <StatusBadge status={invoice.status} />
                    </div>
                    <p className="text-sm text-gray-500 truncate mt-1">
                      {invoice.customerName}
                    </p>
                  </div>
                  <div className="text-right ml-4">
                    <p className="font-semibold text-gray-900">
                      {formatCurrency(invoice.amount)}
                    </p>
                    <p className="text-xs text-gray-500">
                      {invoice.status === 'ANULADA' ? (
                        <span className="text-error-600">Anulada</span>
                      ) : (
                        `Vence ${invoice.dueDate.toLocaleDateString('es-ES', {
                          day: 'numeric',
                          month: 'short',
                        })}`
                      )}
                    </p>
                  </div>
                </Link>
              ))}
              {mockPendingInvoices.length === 0 && (
                <div className="p-8 text-center text-gray-500">
                  <CheckCircle2 className="w-12 h-12 mx-auto text-success-500 mb-3" />
                  <p>¡Todo al día!</p>
                  <p className="text-sm">No tienes facturas pendientes</p>
                </div>
              )}
            </div>
          </Card>
        </motion.div>

        {/* Actividad reciente */}
        <motion.div variants={itemVariants}>
          <Card>
            <div className="p-4 border-b border-gray-100">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-gray-900">
                  Actividad reciente
                </h2>
                <Link
                  to="/invoices"
                  className="text-sm text-primary-600 hover:text-primary-700"
                >
                  Ver historial
                </Link>
              </div>
            </div>
            <div className="divide-y divide-gray-100">
              {mockRecentActivity.map((activity) => (
                <div
                  key={activity.id}
                  className="flex items-start gap-3 p-4"
                >
                  <div className="p-2 bg-gray-100 rounded-lg">
                    {getActivityIcon(activity.type)}
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-gray-900">
                        {getActivityText(activity.type)}
                      </span>
                      <span className="text-gray-400">·</span>
                      <span className="text-sm text-gray-500">
                        {activity.invoiceNumber}
                      </span>
                    </div>
                    <p className="text-sm text-gray-500 truncate">
                      {activity.customerName}
                    </p>
                    {activity.error && (
                      <p className="text-sm text-danger-600 mt-1">
                        {activity.error}
                      </p>
                    )}
                  </div>
                  <div className="text-right">
                    <p className="font-medium text-gray-900">
                      {formatCurrency(activity.amount)}
                    </p>
                    <p className="text-xs text-gray-400">
                      {formatRelativeTime(activity.timestamp)}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </motion.div>
      </div>

      {/* Quick Stats Footer */}
      <motion.div variants={itemVariants}>
        <Card className="p-4 bg-gray-50">
          <div className="flex items-center justify-between text-sm">
            <div className="flex items-center gap-6">
              <div>
                <span className="text-gray-500">Total facturas 2024:</span>
                <span className="ml-2 font-semibold text-gray-900">156</span>
              </div>
              <div className="h-4 w-px bg-gray-300" />
              <div>
                <span className="text-gray-500">Facturado:</span>
                <span className="ml-2 font-semibold text-gray-900">
                  {formatCurrency(287450.00)}
                </span>
              </div>
              <div className="h-4 w-px bg-gray-300" />
              <div>
                <span className="text-gray-500">Cobrado:</span>
                <span className="ml-2 font-semibold text-success-600">
                  {formatCurrency(245320.00)}
                </span>
              </div>
            </div>
            <Link
              to="/reports"
              className="text-primary-600 hover:text-primary-700 font-medium"
            >
              Ver informes →
            </Link>
          </div>
        </Card>
      </motion.div>
    </motion.div>
  )
}
