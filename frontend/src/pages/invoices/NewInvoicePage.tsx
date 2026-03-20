import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import {
  ArrowLeft,
  Plus,
  Trash2,
  Save,
  Send,
  FileSignature,
  Building2,
  User,
  Package,
  Calculator,
  AlertCircle,
  CheckCircle2
} from 'lucide-react'
import { Button } from '@/components/ui/Button'
import { Input, CurrencyInput } from '@/components/ui/Input'
import { Card } from '@/components/ui/Card'

interface InvoiceLine {
  id: string
  description: string
  quantity: number
  unitPrice: number
  unit: string
  taxRate: number
}

interface CustomerData {
  nif: string
  name: string
  address: string
  city: string
  postalCode: string
  country: string
}

const emptyLine: Omit<InvoiceLine, 'id'> = {
  description: '',
  quantity: 1,
  unitPrice: 0,
  unit: 'unidad',
  taxRate: 21,
}

const taxRates = [
  { value: 21, label: 'IVA 21% (General)' },
  { value: 10, label: 'IVA 10% (Reducido)' },
  { value: 4, label: 'IVA 4% (Superreducido)' },
  { value: 0, label: 'Exento de IVA' },
]

function formatCurrency(amount: number): string {
  return new Intl.NumberFormat('es-ES', {
    style: 'currency',
    currency: 'EUR',
  }).format(amount)
}

function generateId(): string {
  return Math.random().toString(36).substring(2, 9)
}

export default function NewInvoicePage() {
  const navigate = useNavigate()
  const [isSaving, setIsSaving] = useState(false)
  const [showSuccess, setShowSuccess] = useState(false)

  // Form state
  const [series, setSeries] = useState('A')
  const [customer, setCustomer] = useState<CustomerData>({
    nif: '',
    name: '',
    address: '',
    city: '',
    postalCode: '',
    country: 'España',
  })
  const [lines, setLines] = useState<InvoiceLine[]>([
    { ...emptyLine, id: generateId() },
  ])
  const [notes, setNotes] = useState('')
  const [paymentTerms, setPaymentTerms] = useState('30')
  const [errors, setErrors] = useState<Record<string, string>>({})

  // Calculations
  const calculateLineTotal = (line: InvoiceLine): number => {
    return line.quantity * line.unitPrice
  }

  const subtotal = lines.reduce((sum, line) => sum + calculateLineTotal(line), 0)

  const taxBreakdown = lines.reduce((acc, line) => {
    const lineTotal = calculateLineTotal(line)
    const taxAmount = lineTotal * (line.taxRate / 100)
    const key = `${line.taxRate}%`
    if (!acc[key]) {
      acc[key] = { rate: line.taxRate, base: 0, amount: 0 }
    }
    acc[key].base += lineTotal
    acc[key].amount += taxAmount
    return acc
  }, {} as Record<string, { rate: number; base: number; amount: number }>)

  const totalTax = Object.values(taxBreakdown).reduce(
    (sum, tax) => sum + tax.amount,
    0
  )

  const total = subtotal + totalTax

  // Handlers
  const addLine = () => {
    setLines([...lines, { ...emptyLine, id: generateId() }])
  }

  const removeLine = (id: string) => {
    if (lines.length > 1) {
      setLines(lines.filter((line) => line.id !== id))
    }
  }

  const updateLine = (id: string, updates: Partial<InvoiceLine>) => {
    setLines(
      lines.map((line) =>
        line.id === id ? { ...line, ...updates } : line
      )
    )
  }

  const validateForm = (): boolean => {
    const newErrors: Record<string, string> = {}

    if (!customer.nif) {
      newErrors.customerNif = 'El NIF es obligatorio'
    }
    if (!customer.name) {
      newErrors.customerName = 'El nombre es obligatorio'
    }

    const hasEmptyLines = lines.some(
      (line) => !line.description || line.unitPrice <= 0
    )
    if (hasEmptyLines) {
      newErrors.lines = 'Completa todos los campos de las líneas'
    }

    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleSave = async (signAfterSave: boolean = false) => {
    if (!validateForm()) return

    setIsSaving(true)

    // Simulate API call
    await new Promise((resolve) => setTimeout(resolve, 1500))

    setIsSaving(false)
    setShowSuccess(true)

    setTimeout(() => {
      if (signAfterSave) {
        navigate('/invoices/1?sign=true')
      } else {
        navigate('/invoices')
      }
    }, 1500)
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4">
          <Link
            to="/invoices"
            className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
          >
            <ArrowLeft className="w-5 h-5 text-gray-500" />
          </Link>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">Nueva Factura</h1>
            <p className="text-gray-500 mt-1">
              Serie {series} · Borrador
            </p>
          </div>
        </div>
        <div className="flex gap-3">
          <Button
            variant="secondary"
            leftIcon={<Save className="w-4 h-4" />}
            onClick={() => handleSave(false)}
            disabled={isSaving}
          >
            Guardar borrador
          </Button>
          <Button
            leftIcon={<FileSignature className="w-4 h-4" />}
            onClick={() => handleSave(true)}
            disabled={isSaving}
            isLoading={isSaving}
          >
            Guardar y firmar
          </Button>
        </div>
      </div>

      {/* Success Overlay */}
      <AnimatePresence>
        {showSuccess && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center bg-white/90"
          >
            <motion.div
              initial={{ scale: 0.8, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              className="text-center"
            >
              <motion.div
                initial={{ scale: 0 }}
                animate={{ scale: 1 }}
                transition={{ type: 'spring', delay: 0.2 }}
                className="w-20 h-20 mx-auto mb-4 bg-success-100 rounded-full flex items-center justify-center"
              >
                <CheckCircle2 className="w-10 h-10 text-success-500" />
              </motion.div>
              <h2 className="text-xl font-semibold text-gray-900">
                Factura guardada
              </h2>
              <p className="text-gray-500 mt-1">Redirigiendo...</p>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Main Form */}
        <div className="lg:col-span-2 space-y-6">
          {/* Customer Section */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <div className="flex items-center gap-2">
                <Building2 className="w-5 h-5 text-gray-400" />
                <h2 className="font-semibold text-gray-900">Cliente</h2>
              </div>
            </div>
            <div className="p-4 space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    NIF / CIF *
                  </label>
                  <Input
                    value={customer.nif}
                    onChange={(e) =>
                      setCustomer({ ...customer, nif: e.target.value.toUpperCase() })
                    }
                    placeholder="B12345678"
                    error={errors.customerNif}
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Nombre o razón social *
                  </label>
                  <Input
                    value={customer.name}
                    onChange={(e) =>
                      setCustomer({ ...customer, name: e.target.value })
                    }
                    placeholder="Empresa S.L."
                    error={errors.customerName}
                  />
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Dirección
                </label>
                <Input
                  value={customer.address}
                  onChange={(e) =>
                    setCustomer({ ...customer, address: e.target.value })
                  }
                  placeholder="Calle Ejemplo, 123"
                />
              </div>
              <div className="grid grid-cols-2 md:grid-cols-3 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Código Postal
                  </label>
                  <Input
                    value={customer.postalCode}
                    onChange={(e) =>
                      setCustomer({ ...customer, postalCode: e.target.value })
                    }
                    placeholder="28001"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Ciudad
                  </label>
                  <Input
                    value={customer.city}
                    onChange={(e) =>
                      setCustomer({ ...customer, city: e.target.value })
                    }
                    placeholder="Madrid"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    País
                  </label>
                  <Input
                    value={customer.country}
                    onChange={(e) =>
                      setCustomer({ ...customer, country: e.target.value })
                    }
                    placeholder="España"
                  />
                </div>
              </div>
            </div>
          </Card>

          {/* Lines Section */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Package className="w-5 h-5 text-gray-400" />
                  <h2 className="font-semibold text-gray-900">
                    Conceptos
                  </h2>
                </div>
                <Button
                  variant="secondary"
                  size="sm"
                  leftIcon={<Plus className="w-4 h-4" />}
                  onClick={addLine}
                >
                  Añadir línea
                </Button>
              </div>
            </div>
            <div className="divide-y divide-gray-100">
              {lines.map((line, index) => (
                <motion.div
                  key={line.id}
                  initial={{ opacity: 0, y: -10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="p-4 space-y-4"
                >
                  <div className="flex items-start justify-between">
                    <span className="text-sm font-medium text-gray-500">
                      Línea {index + 1}
                    </span>
                    {lines.length > 1 && (
                      <button
                        onClick={() => removeLine(line.id)}
                        className="p-1 text-gray-400 hover:text-danger-500 transition-colors"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-1">
                      Descripción *
                    </label>
                    <Input
                      value={line.description}
                      onChange={(e) =>
                        updateLine(line.id, { description: e.target.value })
                      }
                      placeholder="Servicio de consultoría"
                    />
                  </div>
                  <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-1">
                        Cantidad
                      </label>
                      <Input
                        type="number"
                        min="0"
                        step="0.01"
                        value={line.quantity}
                        onChange={(e) =>
                          updateLine(line.id, {
                            quantity: parseFloat(e.target.value) || 0,
                          })
                        }
                      />
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-1">
                        Unidad
                      </label>
                      <select
                        value={line.unit}
                        onChange={(e) =>
                          updateLine(line.id, { unit: e.target.value })
                        }
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
                      >
                        <option value="unidad">Unidad</option>
                        <option value="hora">Hora</option>
                        <option value="día">Día</option>
                        <option value="mes">Mes</option>
                        <option value="kg">Kg</option>
                        <option value="m2">m²</option>
                      </select>
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-1">
                        Precio unitario *
                      </label>
                      <CurrencyInput
                        value={line.unitPrice}
                        onChange={(value) =>
                          updateLine(line.id, { unitPrice: value })
                        }
                      />
                    </div>
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-1">
                        IVA
                      </label>
                      <select
                        value={line.taxRate}
                        onChange={(e) =>
                          updateLine(line.id, {
                            taxRate: parseInt(e.target.value),
                          })
                        }
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
                      >
                        {taxRates.map((rate) => (
                          <option key={rate.value} value={rate.value}>
                            {rate.label}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                  <div className="text-right">
                    <span className="text-sm text-gray-500">Subtotal línea: </span>
                    <span className="font-semibold text-gray-900">
                      {formatCurrency(calculateLineTotal(line))}
                    </span>
                  </div>
                </motion.div>
              ))}
            </div>
            {errors.lines && (
              <div className="px-4 pb-4">
                <div className="flex items-center gap-2 text-danger-600 text-sm">
                  <AlertCircle className="w-4 h-4" />
                  {errors.lines}
                </div>
              </div>
            )}
          </Card>

          {/* Notes Section */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <h2 className="font-semibold text-gray-900">Notas adicionales</h2>
            </div>
            <div className="p-4">
              <textarea
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Notas o condiciones adicionales que aparecerán en la factura..."
                className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent resize-none"
                rows={3}
              />
            </div>
          </Card>
        </div>

        {/* Sidebar - Summary */}
        <div className="space-y-6">
          {/* Invoice Settings */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <h2 className="font-semibold text-gray-900">Configuración</h2>
            </div>
            <div className="p-4 space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Serie
                </label>
                <select
                  value={series}
                  onChange={(e) => setSeries(e.target.value)}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
                >
                  <option value="A">Serie A (General)</option>
                  <option value="B">Serie B (Rectificativas)</option>
                  <option value="R">Serie R (Intracomunitarias)</option>
                </select>
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Fecha de emisión
                </label>
                <Input
                  type="date"
                  defaultValue={new Date().toISOString().split('T')[0]}
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Vencimiento (días)
                </label>
                <select
                  value={paymentTerms}
                  onChange={(e) => setPaymentTerms(e.target.value)}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent"
                >
                  <option value="0">Al contado</option>
                  <option value="15">15 días</option>
                  <option value="30">30 días</option>
                  <option value="45">45 días</option>
                  <option value="60">60 días</option>
                  <option value="90">90 días</option>
                </select>
              </div>
            </div>
          </Card>

          {/* Totals */}
          <Card className="sticky top-6">
            <div className="p-4 border-b border-gray-100">
              <div className="flex items-center gap-2">
                <Calculator className="w-5 h-5 text-gray-400" />
                <h2 className="font-semibold text-gray-900">Resumen</h2>
              </div>
            </div>
            <div className="p-4 space-y-3">
              <div className="flex justify-between text-sm">
                <span className="text-gray-500">Base imponible</span>
                <span className="font-medium text-gray-900">
                  {formatCurrency(subtotal)}
                </span>
              </div>

              {/* Tax breakdown */}
              {Object.entries(taxBreakdown).map(([key, tax]) => (
                <div key={key} className="flex justify-between text-sm">
                  <span className="text-gray-500">
                    IVA {tax.rate}% ({formatCurrency(tax.base)})
                  </span>
                  <span className="font-medium text-gray-900">
                    {formatCurrency(tax.amount)}
                  </span>
                </div>
              ))}

              <div className="border-t border-gray-200 pt-3 mt-3">
                <div className="flex justify-between">
                  <span className="font-semibold text-gray-900">Total</span>
                  <span className="text-xl font-bold text-gray-900">
                    {formatCurrency(total)}
                  </span>
                </div>
              </div>
            </div>

            {/* Quick Actions */}
            <div className="p-4 bg-gray-50 border-t border-gray-100 space-y-2">
              <Button
                fullWidth
                leftIcon={<FileSignature className="w-4 h-4" />}
                onClick={() => handleSave(true)}
                disabled={isSaving}
                isLoading={isSaving}
              >
                Guardar y firmar
              </Button>
              <Button
                variant="secondary"
                fullWidth
                leftIcon={<Save className="w-4 h-4" />}
                onClick={() => handleSave(false)}
                disabled={isSaving}
              >
                Guardar borrador
              </Button>
            </div>
          </Card>

          {/* Legal Notice */}
          <Card className="bg-blue-50 border-blue-200">
            <div className="p-4">
              <p className="text-xs text-blue-700">
                <strong>Nota legal:</strong> Al firmar esta factura, se generará
                un registro de facturación conforme al RD 1007/2023 con
                encadenamiento hash SHA-256, firma digital y sellado temporal.
              </p>
            </div>
          </Card>
        </div>
      </div>
    </div>
  )
}
