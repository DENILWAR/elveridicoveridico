import { useState, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import {
  ArrowLeft,
  FileSignature,
  Download,
  Copy,
  CheckCircle2,
  Clock,
  Shield,
  FileText,
  Hash,
  Lock,
  Fingerprint,
  WifiOff,
  Loader2,
} from 'lucide-react'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { StatusBadge } from '@/components/ui/Badge'
import { Modal, ConfirmModal } from '@/components/ui/Modal'
import { useToast } from '@/components/ui/Toast'
import invoiceService, { type BackendInvoice } from '@/services/invoiceService'

// ─────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────

function formatCurrency(amount: number): string {
  return new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR' }).format(amount)
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('es-ES', {
    day: '2-digit', month: 'long', year: 'numeric',
  })
}

// ─────────────────────────────────────────────
// Signature animation modal (preservada del original)
// ─────────────────────────────────────────────

type SignStep = 'ready' | 'signing' | 'hashing' | 'chaining' | 'complete'

function SignatureAnimation({
  isOpen,
  onConfirm,
  onClose,
  isLoading,
}: {
  isOpen: boolean
  onConfirm: () => void
  onClose: () => void
  isLoading: boolean
}) {
  const [step, setStep] = useState<SignStep>('ready')
  const [progress, setProgress] = useState(0)

  // Reset when modal closes
  useEffect(() => {
    if (!isOpen) { setStep('ready'); setProgress(0) }
  }, [isOpen])

  // Drive animation when API call is in-flight
  useEffect(() => {
    if (!isLoading || !isOpen) return
    if (step === 'ready') setStep('signing')
  }, [isLoading, isOpen, step])

  useEffect(() => {
    if (step === 'signing') {
      const iv = setInterval(() => {
        setProgress((p) => {
          if (p >= 90) { clearInterval(iv); return 90 } // hold at 90 until API replies
          return p + 8
        })
      }, 120)
      return () => clearInterval(iv)
    }
  }, [step])

  const startSigning = () => {
    setStep('signing')
    onConfirm()
  }

  return (
    <Modal
      isOpen={isOpen}
      onClose={step === 'ready' ? onClose : undefined}
      title={step === 'ready' ? 'Firmar Factura' : undefined}
      size="md"
    >
      <div className="py-6">
        {step === 'ready' && (
          <div className="text-center">
            <div className="w-20 h-20 mx-auto mb-6 bg-primary-100 rounded-full flex items-center justify-center">
              <FileSignature className="w-10 h-10 text-primary-600" />
            </div>
            <h3 className="text-lg font-semibold text-gray-900 mb-2">¿Firmar esta factura?</h3>
            <p className="text-gray-500 mb-6">
              Se aplicará firma digital conforme al RD 1007/2023. Esta acción es irreversible.
            </p>
            <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 mb-6 text-left">
              <p className="text-sm text-blue-800 font-medium">Se realizará:</p>
              <ul className="text-sm text-blue-700 mt-2 space-y-1">
                <li>• Firma digital RSA/SHA-256</li>
                <li>• Generación de hash SHA-256</li>
                <li>• Encadenamiento con registro anterior</li>
                <li>• Sellado temporal RFC 3161</li>
                <li>• Registro inmutable (Orden HAC/1177/2024)</li>
              </ul>
            </div>
            <div className="flex gap-3">
              <Button variant="secondary" fullWidth onClick={onClose}>Cancelar</Button>
              <Button fullWidth onClick={startSigning}>
                <Lock className="w-4 h-4 mr-2" />
                Firmar ahora
              </Button>
            </div>
          </div>
        )}

        {step === 'signing' && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="text-center">
            <motion.div
              className="w-24 h-24 mx-auto mb-6 bg-primary-100 rounded-full flex items-center justify-center"
              animate={{ scale: [1, 1.05, 1] }}
              transition={{ repeat: Infinity, duration: 1.5 }}
            >
              <Fingerprint className="w-12 h-12 text-primary-600" />
            </motion.div>
            <h3 className="text-lg font-semibold text-gray-900 mb-2">Firmando documento...</h3>
            <p className="text-gray-500 mb-6">Aplicando firma digital RSA/SHA-256</p>
            <div className="w-full bg-gray-200 rounded-full h-2 mb-2">
              <motion.div
                className="bg-primary-600 h-2 rounded-full"
                animate={{ width: `${progress}%` }}
                transition={{ duration: 0.3 }}
              />
            </div>
            <p className="text-sm text-gray-400">{progress}%</p>
          </motion.div>
        )}

        {step === 'hashing' && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="text-center">
            <motion.div
              className="w-24 h-24 mx-auto mb-6 bg-amber-100 rounded-full flex items-center justify-center"
              animate={{ rotate: 360 }}
              transition={{ repeat: Infinity, duration: 2, ease: 'linear' }}
            >
              <Hash className="w-12 h-12 text-amber-600" />
            </motion.div>
            <h3 className="text-lg font-semibold text-gray-900 mb-2">Generando hash...</h3>
            <p className="text-gray-500">Calculando SHA-256 del documento</p>
          </motion.div>
        )}

        {step === 'complete' && (
          <motion.div
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            className="text-center"
          >
            <motion.div
              className="w-24 h-24 mx-auto mb-6 bg-success-100 rounded-full flex items-center justify-center"
              initial={{ scale: 0 }}
              animate={{ scale: 1 }}
              transition={{ type: 'spring', stiffness: 200 }}
            >
              <CheckCircle2 className="w-12 h-12 text-success-500" />
            </motion.div>
            <h3 className="text-lg font-semibold text-gray-900 mb-2">¡Factura firmada!</h3>
            <p className="text-gray-500">La factura ha sido firmada y registrada correctamente.</p>
          </motion.div>
        )}
      </div>
    </Modal>
  )
}

// ─────────────────────────────────────────────
// Skeleton placeholder for loading state
// ─────────────────────────────────────────────
function DetailSkeleton() {
  return (
    <div className="space-y-6 animate-pulse">
      <div className="flex items-center gap-4">
        <div className="w-9 h-9 bg-gray-200 rounded-lg" />
        <div className="space-y-2">
          <div className="h-6 w-48 bg-gray-200 rounded" />
          <div className="h-4 w-32 bg-gray-100 rounded" />
        </div>
      </div>
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 h-96 bg-gray-100 rounded-xl" />
        <div className="space-y-4">
          <div className="h-40 bg-gray-100 rounded-xl" />
          <div className="h-32 bg-gray-100 rounded-xl" />
        </div>
      </div>
    </div>
  )
}

// ─────────────────────────────────────────────
// Main page
// ─────────────────────────────────────────────

export default function InvoiceDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { toast } = useToast()
  const queryClient = useQueryClient()

  const [showSignModal, setShowSignModal] = useState(false)
  const [showConfirmSign, setShowConfirmSign] = useState(false)

  // ── Fetch invoice ─────────────────────────
  const {
    data: invoice,
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ['invoice', id],
    queryFn: () => invoiceService.getById(id!),
    enabled: !!id,
    staleTime: 1000 * 30,
  })

  // ── Sign mutation with optimistic update ──
  const signMutation = useMutation({
    mutationFn: () => invoiceService.sign(id!),

    // Optimistic: update status to FIRMADA immediately
    onMutate: async () => {
      await queryClient.cancelQueries({ queryKey: ['invoice', id] })
      const previous = queryClient.getQueryData<BackendInvoice>(['invoice', id])

      if (previous) {
        queryClient.setQueryData<BackendInvoice>(['invoice', id], {
          ...previous,
          status: 'FIRMADA',
        })
      }
      return { previous }
    },

    onSuccess: () => {
      // Refetch to get real signed state from backend
      queryClient.invalidateQueries({ queryKey: ['invoice', id] })
      queryClient.invalidateQueries({ queryKey: ['invoices'] })
      toast({ type: 'success', title: 'Factura firmada', description: 'Registro inmutable creado.' })
      setShowSignModal(false)
    },

    onError: (_err, _vars, context) => {
      // Revert optimistic update
      if (context?.previous) {
        queryClient.setQueryData(['invoice', id], context.previous)
      }
      setShowSignModal(false)
      toast({ type: 'error', title: 'Error al firmar', description: 'Inténtalo de nuevo.' })
    },
  })

  // ── Drive sign animation to 'complete' when mutation succeeds ──
  // (handled by modal's isLoading prop + useEffect inside)

  // ── PDF open via Electron shell ───────────
  const handleOpenPdf = async () => {
    if (!id) return
    const pdfUrl = invoiceService.getPdfUrl(id)

    if (window.electron) {
      await window.electron.shell.openExternal(pdfUrl)
    } else {
      // Fallback for browser dev mode
      window.open(pdfUrl, '_blank')
    }
  }

  const handleCopyNumber = () => {
    if (!invoice) return
    navigator.clipboard.writeText(invoice.fullNumber)
    toast({ type: 'success', title: 'Copiado', description: 'Número copiado al portapapeles.' })
  }

  // ── Error state ───────────────────────────
  if (isError) {
    return (
      <div className="space-y-6">
        <Link to="/invoices" className="inline-flex items-center gap-2 text-gray-500 hover:text-gray-700">
          <ArrowLeft className="w-4 h-4" /> Volver
        </Link>
        <Card className="p-12 text-center">
          <WifiOff className="w-12 h-12 mx-auto text-gray-300 mb-4" />
          <h3 className="font-medium text-gray-900 mb-2">No se pudo cargar la factura</h3>
          <p className="text-gray-500 text-sm mb-4">Verifica que el backend esté activo.</p>
          <Button onClick={() => refetch()}>Reintentar</Button>
        </Card>
      </div>
    )
  }

  if (isLoading || !invoice) {
    return <DetailSkeleton />
  }

  const isDraft    = invoice.status === 'BORRADOR'
  const isSigned   = invoice.status === 'FIRMADA'
  const isSent     = invoice.status === 'ENVIADA'
  const isCancelled = invoice.status === 'ANULADA'

  // ── Render ────────────────────────────────
  return (
    <div className="space-y-6">

      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4">
          <Link to="/invoices" className="p-2 hover:bg-gray-100 rounded-lg transition-colors">
            <ArrowLeft className="w-5 h-5 text-gray-500" />
          </Link>
          <div>
            <div className="flex items-center gap-3">
              <h1 className="text-2xl font-bold text-gray-900 font-mono">
                {invoice.fullNumber}
              </h1>
              <button onClick={handleCopyNumber} className="p-1 hover:bg-gray-100 rounded transition-colors">
                <Copy className="w-4 h-4 text-gray-400" />
              </button>
              <StatusBadge status={invoice.status} />
            </div>
            <p className="text-gray-500 mt-1">Emitida el {formatDate(invoice.issueDate)}</p>
          </div>
        </div>

        <div className="flex gap-3">
          {isDraft && (
            <Button
              leftIcon={<FileSignature className="w-4 h-4" />}
              onClick={() => setShowSignModal(true)}
              disabled={signMutation.isPending}
            >
              Firmar
            </Button>
          )}
          {(isSigned || isSent) && (
            <Button
              variant="secondary"
              leftIcon={signMutation.isPending ? <Loader2 className="w-4 h-4 animate-spin" /> : <Download className="w-4 h-4" />}
              onClick={handleOpenPdf}
            >
              Ver PDF
            </Button>
          )}
          {isDraft && (
            <Button variant="secondary" leftIcon={<Download className="w-4 h-4" />} onClick={handleOpenPdf}>
              Ver PDF
            </Button>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">

        {/* Main: invoice preview */}
        <div className="lg:col-span-2 space-y-6">
          <Card className="overflow-hidden">
            {/* Invoice header */}
            <div className="p-6 bg-gray-50 border-b border-gray-200">
              <div className="flex justify-between items-start">
                <div>
                  <h2 className="text-xl font-bold text-gray-900">FACTURA</h2>
                  <p className="text-lg font-mono text-gray-600 mt-1">{invoice.fullNumber}</p>
                </div>
                <div className="text-right">
                  <p className="text-sm text-gray-500">Fecha de emisión</p>
                  <p className="font-medium">{formatDate(invoice.issueDate)}</p>
                  {invoice.dueDate && (
                    <>
                      <p className="text-sm text-gray-500 mt-2">Vencimiento</p>
                      <p className="font-medium">{formatDate(invoice.dueDate)}</p>
                    </>
                  )}
                </div>
              </div>
            </div>

            {/* Issuer / customer */}
            <div className="p-6 border-b border-gray-200">
              <div className="grid grid-cols-2 gap-8">
                <div>
                  <p className="text-sm font-medium text-gray-500 mb-2">DE</p>
                  <p className="font-semibold text-gray-900">{invoice.issuerName}</p>
                  <p className="text-gray-600 font-mono text-sm">{invoice.issuerNif}</p>
                  {invoice.issuerAddress && <p className="text-gray-600 text-sm">{invoice.issuerAddress}</p>}
                  {invoice.issuerEmail && <p className="text-gray-500 text-sm">{invoice.issuerEmail}</p>}
                </div>
                <div>
                  <p className="text-sm font-medium text-gray-500 mb-2">PARA</p>
                  <p className="font-semibold text-gray-900">{invoice.customerName}</p>
                  <p className="text-gray-600 font-mono text-sm">{invoice.customerNif}</p>
                  {invoice.customerAddress && <p className="text-gray-600 text-sm">{invoice.customerAddress}</p>}
                  {invoice.customerEmail && <p className="text-gray-500 text-sm">{invoice.customerEmail}</p>}
                </div>
              </div>
            </div>

            {/* Line items */}
            {invoice.lines.length > 0 && (
              <div className="p-6 border-b border-gray-200">
                <table className="w-full">
                  <thead>
                    <tr className="text-left text-sm font-medium text-gray-500 border-b border-gray-200">
                      <th className="pb-3">Concepto</th>
                      <th className="pb-3 text-right">Cant.</th>
                      <th className="pb-3 text-right">Precio</th>
                      <th className="pb-3 text-right">Neto</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {invoice.lines.map((line) => (
                      <tr key={line.lineNumber}>
                        <td className="py-4">
                          <p className="font-medium text-gray-900">{line.description}</p>
                          {line.discountRate > 0 && (
                            <p className="text-xs text-gray-400">Dto: {line.discountRate}%</p>
                          )}
                        </td>
                        <td className="py-4 text-right text-gray-600 text-sm">
                          {line.quantity} {line.unit}
                        </td>
                        <td className="py-4 text-right text-gray-600 text-sm">
                          {formatCurrency(line.unitPrice)}
                        </td>
                        <td className="py-4 text-right font-medium text-gray-900">
                          {formatCurrency(line.netAmount)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            {/* Taxes + totals */}
            <div className="p-6 bg-gray-50">
              <div className="flex justify-end">
                <div className="w-64 space-y-2">
                  <div className="flex justify-between text-sm">
                    <span className="text-gray-500">Base imponible</span>
                    <span className="text-gray-900">{formatCurrency(invoice.taxableBase)}</span>
                  </div>
                  {invoice.taxes.map((tax, i) => (
                    <div key={i} className="flex justify-between text-sm">
                      <span className="text-gray-500">
                        {tax.isWithheld ? '↓ ' : ''}{tax.taxType} ({tax.taxRate}%)
                      </span>
                      <span className={tax.isWithheld ? 'text-error-600' : 'text-gray-900'}>
                        {tax.isWithheld ? '-' : ''}{formatCurrency(tax.taxAmount)}
                      </span>
                    </div>
                  ))}
                  <div className="flex justify-between text-lg font-bold pt-2 border-t border-gray-300">
                    <span className="text-gray-900">Total</span>
                    <span className="text-gray-900">{formatCurrency(invoice.totalAmount)}</span>
                  </div>
                </div>
              </div>
            </div>

            {/* Notes */}
            {invoice.notes && (
              <div className="p-6 border-t border-gray-200">
                <p className="text-sm text-gray-500 mb-1">Notas</p>
                <p className="text-gray-700 text-sm">{invoice.notes}</p>
              </div>
            )}
          </Card>
        </div>

        {/* Sidebar */}
        <div className="space-y-6">

          {/* Status timeline */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <h3 className="font-semibold text-gray-900">Estado</h3>
            </div>
            <div className="p-4 space-y-3">
              <TimelineItem
                label="Creada"
                date={invoice.createdAt}
                done={true}
              />
              <TimelineItem
                label="Firmada"
                date={invoice.status !== 'BORRADOR' ? invoice.updatedAt : undefined}
                done={invoice.status !== 'BORRADOR'}
                pending={invoice.status === 'BORRADOR'}
              />
              <TimelineItem
                label="Enviada"
                done={isSent}
                pending={isSigned}
              />
            </div>
          </Card>

          {/* Signature info */}
          {invoice.digitalSignature && (
            <Card>
              <div className="p-4 border-b border-gray-100">
                <div className="flex items-center gap-2">
                  <Shield className="w-5 h-5 text-success-500" />
                  <h3 className="font-semibold text-gray-900">Firma Digital</h3>
                </div>
              </div>
              <div className="p-4 space-y-3">
                <div>
                  <p className="text-xs text-gray-500 mb-1">Huella digital (truncada)</p>
                  <p className="font-mono text-xs text-gray-700 bg-gray-100 p-2 rounded break-all">
                    {invoice.digitalSignature.substring(0, 80)}…
                  </p>
                </div>
              </div>
            </Card>
          )}

          {/* Quick actions */}
          <Card>
            <div className="p-4 border-b border-gray-100">
              <h3 className="font-semibold text-gray-900">Acciones</h3>
            </div>
            <div className="p-2">
              <button
                onClick={handleOpenPdf}
                className="w-full flex items-center gap-3 px-3 py-2 text-left hover:bg-gray-50 rounded-lg transition-colors"
              >
                <FileText className="w-4 h-4 text-gray-400" />
                <span className="text-gray-700">Ver / Descargar PDF</span>
              </button>
              {isDraft && !isCancelled && (
                <button
                  onClick={() => setShowSignModal(true)}
                  disabled={signMutation.isPending}
                  className="w-full flex items-center gap-3 px-3 py-2 text-left hover:bg-gray-50 rounded-lg transition-colors"
                >
                  <Lock className="w-4 h-4 text-gray-400" />
                  <span className="text-gray-700">Firmar factura</span>
                </button>
              )}
            </div>
          </Card>
        </div>
      </div>

      {/* Signature animation modal */}
      <SignatureAnimation
        isOpen={showSignModal}
        onConfirm={() => signMutation.mutate()}
        onClose={() => setShowSignModal(false)}
        isLoading={signMutation.isPending}
      />

      {/* Unused — kept for future AEAT confirm flow */}
      <ConfirmModal
        isOpen={showConfirmSign}
        onClose={() => setShowConfirmSign(false)}
        onConfirm={() => setShowConfirmSign(false)}
        title="Confirmar"
        message=""
      />
    </div>
  )
}

// ─────────────────────────────────────────────
// Timeline item
// ─────────────────────────────────────────────
function TimelineItem({
  label,
  date,
  done,
  pending,
}: {
  label: string
  date?: string
  done: boolean
  pending?: boolean
}) {
  return (
    <div className="flex items-start gap-3">
      <div
        className={`w-6 h-6 rounded-full flex items-center justify-center flex-shrink-0 mt-0.5 ${
          done ? 'bg-success-100' : 'bg-gray-100'
        }`}
      >
        {done ? (
          <CheckCircle2 className="w-4 h-4 text-success-500" />
        ) : (
          <Clock className={`w-4 h-4 ${pending ? 'text-warning-400' : 'text-gray-400'}`} />
        )}
      </div>
      <div>
        <p className={`font-medium ${done ? 'text-gray-900' : 'text-gray-400'}`}>{label}</p>
        {date && (
          <p className="text-xs text-gray-400">{new Date(date).toLocaleDateString('es-ES')}</p>
        )}
      </div>
    </div>
  )
}
