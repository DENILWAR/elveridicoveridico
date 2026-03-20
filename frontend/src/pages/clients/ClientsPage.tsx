import { useState, useMemo } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  Plus,
  Search,
  Building2,
  User,
  MoreHorizontal,
  Edit,
  Trash2,
  FileText,
  Mail,
  Phone,
  MapPin,
  TrendingUp,
  AlertCircle
} from 'lucide-react'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { Modal, ConfirmModal } from '@/components/ui/Modal'
import { useToast } from '@/components/ui/Toast'

// Types
interface Client {
  id: string
  type: 'company' | 'individual'
  nif: string
  name: string
  email?: string
  phone?: string
  address?: string
  city?: string
  postalCode?: string
  country: string
  totalInvoiced: number
  invoiceCount: number
  lastInvoiceDate?: Date
  createdAt: Date
}

// Mock data
const mockClients: Client[] = [
  {
    id: '1',
    type: 'company',
    nif: 'B12345678',
    name: 'Empresa Ejemplo S.L.',
    email: 'contacto@ejemplo.com',
    phone: '+34 912 345 678',
    address: 'Calle Mayor, 123',
    city: 'Madrid',
    postalCode: '28001',
    country: 'España',
    totalInvoiced: 45780.50,
    invoiceCount: 23,
    lastInvoiceDate: new Date(2024, 0, 25),
    createdAt: new Date(2023, 5, 15),
  },
  {
    id: '2',
    type: 'company',
    nif: 'A87654321',
    name: 'Cliente Demo S.A.',
    email: 'admin@clientedemo.es',
    phone: '+34 934 567 890',
    address: 'Av. Diagonal, 456',
    city: 'Barcelona',
    postalCode: '08006',
    country: 'España',
    totalInvoiced: 32100.00,
    invoiceCount: 15,
    lastInvoiceDate: new Date(2024, 0, 20),
    createdAt: new Date(2023, 8, 10),
  },
  {
    id: '3',
    type: 'company',
    nif: 'B11223344',
    name: 'Servicios Tech S.L.',
    email: 'info@serviciostech.com',
    address: 'Polígono Industrial, Nave 5',
    city: 'Valencia',
    postalCode: '46001',
    country: 'España',
    totalInvoiced: 18500.00,
    invoiceCount: 8,
    lastInvoiceDate: new Date(2024, 0, 15),
    createdAt: new Date(2023, 10, 1),
  },
  {
    id: '4',
    type: 'individual',
    nif: '12345678A',
    name: 'Juan García López',
    email: 'juan.garcia@email.com',
    phone: '+34 655 123 456',
    city: 'Sevilla',
    country: 'España',
    totalInvoiced: 2400.00,
    invoiceCount: 3,
    lastInvoiceDate: new Date(2024, 0, 10),
    createdAt: new Date(2023, 11, 20),
  },
  {
    id: '5',
    type: 'company',
    nif: 'B99887766',
    name: 'Consulting Pro S.L.',
    email: 'contacto@consultingpro.es',
    address: 'Plaza España, 10',
    city: 'Bilbao',
    postalCode: '48001',
    country: 'España',
    totalInvoiced: 67890.00,
    invoiceCount: 45,
    lastInvoiceDate: new Date(2024, 0, 24),
    createdAt: new Date(2022, 3, 5),
  },
]

function formatCurrency(amount: number): string {
  return new Intl.NumberFormat('es-ES', {
    style: 'currency',
    currency: 'EUR',
  }).format(amount)
}

function formatDate(date: Date): string {
  return date.toLocaleDateString('es-ES', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })
}

// Client Form Component
function ClientFormModal({
  isOpen,
  onClose,
  client,
  onSave,
}: {
  isOpen: boolean
  onClose: () => void
  client?: Client | null
  onSave: (data: Partial<Client>) => void
}) {
  const [formData, setFormData] = useState({
    type: client?.type || 'company',
    nif: client?.nif || '',
    name: client?.name || '',
    email: client?.email || '',
    phone: client?.phone || '',
    address: client?.address || '',
    city: client?.city || '',
    postalCode: client?.postalCode || '',
    country: client?.country || 'España',
  })
  const [errors, setErrors] = useState<Record<string, string>>({})

  const handleSubmit = () => {
    const newErrors: Record<string, string> = {}
    if (!formData.nif) newErrors.nif = 'El NIF es obligatorio'
    if (!formData.name) newErrors.name = 'El nombre es obligatorio'

    if (Object.keys(newErrors).length > 0) {
      setErrors(newErrors)
      return
    }

    onSave(formData as Partial<Client>)
  }

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={client ? 'Editar cliente' : 'Nuevo cliente'}
      size="lg"
    >
      <div className="space-y-4">
        {/* Type Selection */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">
            Tipo de cliente
          </label>
          <div className="flex gap-4">
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="radio"
                name="type"
                value="company"
                checked={formData.type === 'company'}
                onChange={(e) =>
                  setFormData({ ...formData, type: e.target.value as 'company' })
                }
                className="w-4 h-4 text-primary-600"
              />
              <Building2 className="w-4 h-4 text-gray-400" />
              <span className="text-gray-700">Empresa</span>
            </label>
            <label className="flex items-center gap-2 cursor-pointer">
              <input
                type="radio"
                name="type"
                value="individual"
                checked={formData.type === 'individual'}
                onChange={(e) =>
                  setFormData({ ...formData, type: e.target.value as 'individual' })
                }
                className="w-4 h-4 text-primary-600"
              />
              <User className="w-4 h-4 text-gray-400" />
              <span className="text-gray-700">Autónomo / Particular</span>
            </label>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              {formData.type === 'company' ? 'CIF' : 'NIF'} *
            </label>
            <Input
              value={formData.nif}
              onChange={(e) =>
                setFormData({ ...formData, nif: e.target.value.toUpperCase() })
              }
              placeholder={formData.type === 'company' ? 'B12345678' : '12345678A'}
              error={errors.nif}
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              {formData.type === 'company' ? 'Razón social' : 'Nombre completo'} *
            </label>
            <Input
              value={formData.name}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              placeholder={
                formData.type === 'company' ? 'Empresa S.L.' : 'Juan García López'
              }
              error={errors.name}
            />
          </div>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Email
            </label>
            <Input
              type="email"
              value={formData.email}
              onChange={(e) => setFormData({ ...formData, email: e.target.value })}
              placeholder="contacto@empresa.com"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Teléfono
            </label>
            <Input
              type="tel"
              value={formData.phone}
              onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
              placeholder="+34 912 345 678"
            />
          </div>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">
            Dirección
          </label>
          <Input
            value={formData.address}
            onChange={(e) => setFormData({ ...formData, address: e.target.value })}
            placeholder="Calle Mayor, 123"
          />
        </div>

        <div className="grid grid-cols-3 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Código Postal
            </label>
            <Input
              value={formData.postalCode}
              onChange={(e) =>
                setFormData({ ...formData, postalCode: e.target.value })
              }
              placeholder="28001"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Ciudad
            </label>
            <Input
              value={formData.city}
              onChange={(e) => setFormData({ ...formData, city: e.target.value })}
              placeholder="Madrid"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              País
            </label>
            <Input
              value={formData.country}
              onChange={(e) =>
                setFormData({ ...formData, country: e.target.value })
              }
              placeholder="España"
            />
          </div>
        </div>

        <div className="flex gap-3 pt-4">
          <Button variant="secondary" fullWidth onClick={onClose}>
            Cancelar
          </Button>
          <Button fullWidth onClick={handleSubmit}>
            {client ? 'Guardar cambios' : 'Crear cliente'}
          </Button>
        </div>
      </div>
    </Modal>
  )
}

export default function ClientsPage() {
  const { toast } = useToast()
  const [searchQuery, setSearchQuery] = useState('')
  const [clients, setClients] = useState<Client[]>(mockClients)
  const [showClientModal, setShowClientModal] = useState(false)
  const [editingClient, setEditingClient] = useState<Client | null>(null)
  const [deletingClient, setDeletingClient] = useState<Client | null>(null)

  // Filter clients
  const filteredClients = useMemo(() => {
    if (!searchQuery) return clients

    const query = searchQuery.toLowerCase()
    return clients.filter(
      (client) =>
        client.name.toLowerCase().includes(query) ||
        client.nif.toLowerCase().includes(query) ||
        client.email?.toLowerCase().includes(query)
    )
  }, [clients, searchQuery])

  // Stats
  const stats = useMemo(() => {
    const totalClients = clients.length
    const totalInvoiced = clients.reduce((sum, c) => sum + c.totalInvoiced, 0)
    const avgInvoiced = totalInvoiced / totalClients
    return { totalClients, totalInvoiced, avgInvoiced }
  }, [clients])

  const handleSaveClient = (data: Partial<Client>) => {
    if (editingClient) {
      // Update existing
      setClients(
        clients.map((c) =>
          c.id === editingClient.id ? { ...c, ...data } : c
        )
      )
      toast({
        type: 'success',
        title: 'Cliente actualizado',
        description: 'Los datos del cliente han sido actualizados.',
      })
    } else {
      // Create new
      const newClient: Client = {
        id: Math.random().toString(36).substr(2, 9),
        type: data.type || 'company',
        nif: data.nif || '',
        name: data.name || '',
        email: data.email,
        phone: data.phone,
        address: data.address,
        city: data.city,
        postalCode: data.postalCode,
        country: data.country || 'España',
        totalInvoiced: 0,
        invoiceCount: 0,
        createdAt: new Date(),
      }
      setClients([newClient, ...clients])
      toast({
        type: 'success',
        title: 'Cliente creado',
        description: 'El nuevo cliente ha sido añadido correctamente.',
      })
    }
    setShowClientModal(false)
    setEditingClient(null)
  }

  const handleDeleteClient = () => {
    if (!deletingClient) return
    setClients(clients.filter((c) => c.id !== deletingClient.id))
    setDeletingClient(null)
    toast({
      type: 'success',
      title: 'Cliente eliminado',
      description: 'El cliente ha sido eliminado de tu base de datos.',
    })
  }

  const openEditModal = (client: Client) => {
    setEditingClient(client)
    setShowClientModal(true)
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Clientes</h1>
          <p className="text-gray-500 mt-1">
            Gestiona tu base de datos de clientes
          </p>
        </div>
        <Button
          leftIcon={<Plus className="w-4 h-4" />}
          onClick={() => {
            setEditingClient(null)
            setShowClientModal(true)
          }}
        >
          Nuevo Cliente
        </Button>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card className="p-4">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-primary-100 rounded-lg">
              <Building2 className="w-5 h-5 text-primary-600" />
            </div>
            <div>
              <p className="text-sm text-gray-500">Total clientes</p>
              <p className="text-xl font-bold text-gray-900">
                {stats.totalClients}
              </p>
            </div>
          </div>
        </Card>
        <Card className="p-4">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-success-100 rounded-lg">
              <TrendingUp className="w-5 h-5 text-success-600" />
            </div>
            <div>
              <p className="text-sm text-gray-500">Total facturado</p>
              <p className="text-xl font-bold text-gray-900">
                {formatCurrency(stats.totalInvoiced)}
              </p>
            </div>
          </div>
        </Card>
        <Card className="p-4">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-blue-100 rounded-lg">
              <FileText className="w-5 h-5 text-blue-600" />
            </div>
            <div>
              <p className="text-sm text-gray-500">Media por cliente</p>
              <p className="text-xl font-bold text-gray-900">
                {formatCurrency(stats.avgInvoiced)}
              </p>
            </div>
          </div>
        </Card>
      </div>

      {/* Search */}
      <Card className="p-4">
        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
          <Input
            type="text"
            placeholder="Buscar por nombre, NIF o email..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="pl-10"
          />
        </div>
      </Card>

      {/* Clients List */}
      <Card>
        <div className="divide-y divide-gray-100">
          <AnimatePresence>
            {filteredClients.map((client) => (
              <motion.div
                key={client.id}
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                layout
                className="p-4 hover:bg-gray-50 transition-colors"
              >
                <div className="flex items-start justify-between">
                  <div className="flex items-start gap-4">
                    <div
                      className={`p-3 rounded-lg ${
                        client.type === 'company'
                          ? 'bg-primary-100'
                          : 'bg-gray-100'
                      }`}
                    >
                      {client.type === 'company' ? (
                        <Building2
                          className={`w-6 h-6 ${
                            client.type === 'company'
                              ? 'text-primary-600'
                              : 'text-gray-600'
                          }`}
                        />
                      ) : (
                        <User className="w-6 h-6 text-gray-600" />
                      )}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2">
                        <h3 className="font-semibold text-gray-900">
                          {client.name}
                        </h3>
                        <Badge variant="secondary" size="sm">
                          {client.nif}
                        </Badge>
                      </div>
                      <div className="flex items-center gap-4 mt-1 text-sm text-gray-500">
                        {client.email && (
                          <div className="flex items-center gap-1">
                            <Mail className="w-3 h-3" />
                            {client.email}
                          </div>
                        )}
                        {client.phone && (
                          <div className="flex items-center gap-1">
                            <Phone className="w-3 h-3" />
                            {client.phone}
                          </div>
                        )}
                        {client.city && (
                          <div className="flex items-center gap-1">
                            <MapPin className="w-3 h-3" />
                            {client.city}
                          </div>
                        )}
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-6">
                    <div className="text-right">
                      <p className="font-semibold text-gray-900">
                        {formatCurrency(client.totalInvoiced)}
                      </p>
                      <p className="text-sm text-gray-500">
                        {client.invoiceCount} facturas
                      </p>
                    </div>
                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => openEditModal(client)}
                        className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
                        title="Editar"
                      >
                        <Edit className="w-4 h-4 text-gray-400" />
                      </button>
                      <button
                        onClick={() => setDeletingClient(client)}
                        className="p-2 hover:bg-red-50 rounded-lg transition-colors"
                        title="Eliminar"
                      >
                        <Trash2 className="w-4 h-4 text-gray-400 hover:text-red-500" />
                      </button>
                    </div>
                  </div>
                </div>
              </motion.div>
            ))}
          </AnimatePresence>
        </div>

        {/* Empty State */}
        {filteredClients.length === 0 && (
          <div className="p-12 text-center">
            <Building2 className="w-12 h-12 mx-auto text-gray-300 mb-4" />
            <h3 className="font-medium text-gray-900 mb-1">
              No se encontraron clientes
            </h3>
            <p className="text-gray-500 text-sm mb-4">
              {searchQuery
                ? 'Prueba con otros términos de búsqueda'
                : 'Añade tu primer cliente para empezar'}
            </p>
            {!searchQuery && (
              <Button
                onClick={() => {
                  setEditingClient(null)
                  setShowClientModal(true)
                }}
              >
                <Plus className="w-4 h-4 mr-2" />
                Nuevo Cliente
              </Button>
            )}
          </div>
        )}
      </Card>

      {/* Client Form Modal */}
      <ClientFormModal
        isOpen={showClientModal}
        onClose={() => {
          setShowClientModal(false)
          setEditingClient(null)
        }}
        client={editingClient}
        onSave={handleSaveClient}
      />

      {/* Delete Confirmation */}
      <ConfirmModal
        isOpen={!!deletingClient}
        onClose={() => setDeletingClient(null)}
        onConfirm={handleDeleteClient}
        title="Eliminar cliente"
        message={`¿Estás seguro de que quieres eliminar a "${deletingClient?.name}"? Esta acción no se puede deshacer.`}
        confirmText="Eliminar"
        cancelText="Cancelar"
        variant="danger"
      />
    </div>
  )
}
