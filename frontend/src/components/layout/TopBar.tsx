import { useState, useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { Search, Bell, User, FileText, Users, Command } from 'lucide-react'
import { cn } from '@/utils/cn'

interface SearchResult {
  type: 'invoice' | 'client'
  id: string
  title: string
  subtitle: string
  path: string
}

export function TopBar() {
  const [isSearchOpen, setIsSearchOpen] = useState(false)
  const [searchQuery, setSearchQuery] = useState('')
  const [searchResults, setSearchResults] = useState<SearchResult[]>([])
  const [selectedIndex, setSelectedIndex] = useState(0)
  const searchRef = useRef<HTMLInputElement>(null)
  const navigate = useNavigate()

  // Keyboard shortcut to open search (Cmd/Ctrl + K)
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key === 'k') {
        e.preventDefault()
        setIsSearchOpen(true)
      }
      if (e.key === 'Escape') {
        setIsSearchOpen(false)
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [])

  // Focus input when search opens
  useEffect(() => {
    if (isSearchOpen && searchRef.current) {
      searchRef.current.focus()
    }
  }, [isSearchOpen])

  // Mock search - Replace with actual API call
  useEffect(() => {
    if (searchQuery.length < 2) {
      setSearchResults([])
      return
    }

    // Simulated search results
    const mockResults: SearchResult[] = [
      {
        type: 'client',
        id: '1',
        title: 'Bar Manolo S.L.',
        subtitle: 'B12345678 · 3 facturas',
        path: '/clients/1',
      },
      {
        type: 'invoice',
        id: '1',
        title: 'A/2026/0034',
        subtitle: 'Bar Manolo S.L. · €847,00',
        path: '/invoices/1',
      },
    ].filter(
      (r) =>
        r.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
        r.subtitle.toLowerCase().includes(searchQuery.toLowerCase())
    )

    setSearchResults(mockResults)
    setSelectedIndex(0)
  }, [searchQuery])

  // Handle keyboard navigation in results
  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      setSelectedIndex((prev) =>
        prev < searchResults.length - 1 ? prev + 1 : prev
      )
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      setSelectedIndex((prev) => (prev > 0 ? prev - 1 : prev))
    } else if (e.key === 'Enter' && searchResults[selectedIndex]) {
      navigate(searchResults[selectedIndex].path)
      setIsSearchOpen(false)
      setSearchQuery('')
    }
  }

  return (
    <>
      <header className="h-16 bg-white border-b border-gray-200 flex items-center justify-between px-6">
        {/* Search Trigger */}
        <button
          onClick={() => setIsSearchOpen(true)}
          className="flex items-center gap-3 px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg text-gray-500 hover:bg-gray-100 transition-colors w-80"
        >
          <Search className="w-4 h-4" />
          <span className="text-sm">Buscar facturas, clientes...</span>
          <span className="ml-auto flex items-center gap-1 text-xs text-gray-400">
            <Command className="w-3 h-3" />K
          </span>
        </button>

        {/* Right side actions */}
        <div className="flex items-center gap-3">
          {/* Notifications */}
          <button className="relative p-2 text-gray-500 hover:text-gray-700 hover:bg-gray-100 rounded-lg transition-colors">
            <Bell className="w-5 h-5" />
            {/* Notification badge */}
            <span className="absolute top-1 right-1 w-2 h-2 bg-error-500 rounded-full" />
          </button>

          {/* User menu */}
          <button className="flex items-center gap-2 px-3 py-2 hover:bg-gray-100 rounded-lg transition-colors">
            <div className="w-8 h-8 bg-primary-100 rounded-full flex items-center justify-center">
              <User className="w-4 h-4 text-primary-600" />
            </div>
            <span className="text-sm font-medium text-gray-700">Mi cuenta</span>
          </button>
        </div>
      </header>

      {/* Search Modal (Command Center) */}
      <AnimatePresence>
        {isSearchOpen && (
          <>
            {/* Overlay */}
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50"
              onClick={() => setIsSearchOpen(false)}
            />

            {/* Search Dialog */}
            <motion.div
              initial={{ opacity: 0, scale: 0.95, y: -20 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.95, y: -20 }}
              transition={{ duration: 0.15 }}
              className="fixed top-[20%] left-1/2 -translate-x-1/2 w-full max-w-xl z-50"
            >
              <div className="bg-white rounded-xl shadow-2xl overflow-hidden">
                {/* Search Input */}
                <div className="flex items-center gap-3 px-4 py-3 border-b border-gray-100">
                  <Search className="w-5 h-5 text-gray-400" />
                  <input
                    ref={searchRef}
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    onKeyDown={handleKeyDown}
                    placeholder="Buscar facturas, clientes..."
                    className="flex-1 text-lg outline-none placeholder:text-gray-400"
                  />
                  <button
                    onClick={() => setIsSearchOpen(false)}
                    className="text-xs text-gray-400 px-2 py-1 bg-gray-100 rounded"
                  >
                    ESC
                  </button>
                </div>

                {/* Results */}
                {searchResults.length > 0 && (
                  <div className="py-2 max-h-80 overflow-y-auto">
                    {/* Group by type */}
                    {['client', 'invoice'].map((type) => {
                      const results = searchResults.filter((r) => r.type === type)
                      if (results.length === 0) return null

                      return (
                        <div key={type}>
                          <p className="px-4 py-2 text-xs font-semibold text-gray-500 uppercase">
                            {type === 'client' ? 'Clientes' : 'Facturas'}
                          </p>
                          {results.map((result, idx) => {
                            const globalIdx = searchResults.indexOf(result)
                            return (
                              <button
                                key={result.id}
                                onClick={() => {
                                  navigate(result.path)
                                  setIsSearchOpen(false)
                                  setSearchQuery('')
                                }}
                                className={cn(
                                  'w-full flex items-center gap-3 px-4 py-3 text-left transition-colors',
                                  globalIdx === selectedIndex
                                    ? 'bg-primary-50'
                                    : 'hover:bg-gray-50'
                                )}
                              >
                                {result.type === 'client' ? (
                                  <Users className="w-5 h-5 text-gray-400" />
                                ) : (
                                  <FileText className="w-5 h-5 text-gray-400" />
                                )}
                                <div>
                                  <p className="font-medium text-gray-900">
                                    {result.title}
                                  </p>
                                  <p className="text-sm text-gray-500">
                                    {result.subtitle}
                                  </p>
                                </div>
                              </button>
                            )
                          })}
                        </div>
                      )
                    })}
                  </div>
                )}

                {/* Empty state */}
                {searchQuery.length >= 2 && searchResults.length === 0 && (
                  <div className="py-8 text-center">
                    <p className="text-gray-500">No se encontraron resultados</p>
                  </div>
                )}

                {/* Help text */}
                {searchQuery.length < 2 && (
                  <div className="py-4 px-4 text-center text-sm text-gray-500">
                    <p>Escribe para buscar facturas o clientes</p>
                    <p className="mt-1 text-xs text-gray-400">
                      Usa ↑↓ para navegar, Enter para seleccionar
                    </p>
                  </div>
                )}
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>
    </>
  )
}
