import { create } from 'zustand'

export type InvoiceStatus = 'BORRADOR' | 'FIRMADA' | 'ENVIADA' | 'COBRADA' | 'VENCIDA' | 'ANULADA'

export interface InvoiceLine {
  id: string
  lineNumber: number
  description: string
  quantity: number
  unit: string
  unitPrice: number
  discountRate: number
  netAmount: number
}

export interface TaxLine {
  id: string
  taxType: string
  description: string
  taxableBase: number
  taxRate: number
  taxAmount: number
  isWithheld: boolean
}

export interface Invoice {
  id: string
  series: string
  number: string
  fullNumber: string
  issueDate: string
  operationDate?: string
  status: InvoiceStatus

  // Emisor
  issuerNif: string
  issuerName: string
  issuerAddress?: string

  // Cliente
  customerNif: string
  customerName: string
  customerAddress?: string
  customerEmail?: string

  // Líneas y totales
  lines: InvoiceLine[]
  taxes: TaxLine[]
  taxableBase: number
  totalTax: number
  totalAmount: number

  // Metadatos
  description?: string
  notes?: string
  paymentMethod?: string
  invoiceType: string

  // Firma digital
  digitalSignature?: string
  signedAt?: string
  qrCode?: string

  // Timestamps
  createdAt: string
  updatedAt?: string
}

interface InvoiceState {
  invoices: Invoice[]
  selectedInvoice: Invoice | null
  isLoading: boolean
  error: string | null

  // Draft invoice being created/edited
  draftInvoice: Partial<Invoice> | null

  // Actions
  setInvoices: (invoices: Invoice[]) => void
  addInvoice: (invoice: Invoice) => void
  updateInvoice: (id: string, data: Partial<Invoice>) => void
  deleteInvoice: (id: string) => void
  selectInvoice: (invoice: Invoice | null) => void
  setLoading: (loading: boolean) => void
  setError: (error: string | null) => void

  // Draft actions
  setDraftInvoice: (draft: Partial<Invoice> | null) => void
  updateDraftInvoice: (data: Partial<Invoice>) => void
  clearDraft: () => void

  // Computed
  getInvoicesByStatus: (status: InvoiceStatus) => Invoice[]
  getRecentInvoices: (limit: number) => Invoice[]
}

export const useInvoiceStore = create<InvoiceState>((set, get) => ({
  invoices: [],
  selectedInvoice: null,
  isLoading: false,
  error: null,
  draftInvoice: null,

  setInvoices: (invoices) => set({ invoices }),

  addInvoice: (invoice) =>
    set((state) => ({
      invoices: [invoice, ...state.invoices],
    })),

  updateInvoice: (id, data) =>
    set((state) => ({
      invoices: state.invoices.map((inv) =>
        inv.id === id ? { ...inv, ...data } : inv
      ),
      selectedInvoice:
        state.selectedInvoice?.id === id
          ? { ...state.selectedInvoice, ...data }
          : state.selectedInvoice,
    })),

  deleteInvoice: (id) =>
    set((state) => ({
      invoices: state.invoices.filter((inv) => inv.id !== id),
      selectedInvoice:
        state.selectedInvoice?.id === id ? null : state.selectedInvoice,
    })),

  selectInvoice: (invoice) => set({ selectedInvoice: invoice }),

  setLoading: (loading) => set({ isLoading: loading }),

  setError: (error) => set({ error }),

  setDraftInvoice: (draft) => set({ draftInvoice: draft }),

  updateDraftInvoice: (data) =>
    set((state) => ({
      draftInvoice: state.draftInvoice
        ? { ...state.draftInvoice, ...data }
        : data,
    })),

  clearDraft: () => set({ draftInvoice: null }),

  getInvoicesByStatus: (status) => {
    return get().invoices.filter((inv) => inv.status === status)
  },

  getRecentInvoices: (limit) => {
    return get()
      .invoices.sort(
        (a, b) =>
          new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
      )
      .slice(0, limit)
  },
}))

// Selector hooks
export const useInvoices = () => useInvoiceStore((state) => state.invoices)
export const useSelectedInvoice = () =>
  useInvoiceStore((state) => state.selectedInvoice)
export const useDraftInvoice = () =>
  useInvoiceStore((state) => state.draftInvoice)
