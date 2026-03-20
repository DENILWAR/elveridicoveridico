# VERIDICO — Especificación UI/UX Completa

## Sistema de Facturación con Firma Digital
### Diseño de Interfaz para Usuarios No Técnicos

---

## 1. FILOSOFÍA DE DISEÑO

### 1.1 Principios Fundamentales

```
┌─────────────────────────────────────────────────────────────────┐
│                    PIRÁMIDE DE DISEÑO                           │
│                                                                 │
│                         CONFIANZA                               │
│                            ▲                                    │
│                           / \                                   │
│                          /   \                                  │
│                         /     \                                 │
│                        / SIMPLE \                               │
│                       /    +     \                              │
│                      /   SEGURO   \                             │
│                     /_______________\                           │
│                    /                 \                          │
│                   /    ACCESIBLE      \                         │
│                  /_____________________\                        │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

**Mantra del diseño:** *"Si mi madre de 65 años no puede usarlo sin ayuda, está mal diseñado."*

### 1.2 Paleta de Colores — "Banca Moderna"

```css
/* === COLORES PRIMARIOS === */
--primary-navy:      #1A2B4A;    /* Confianza, estabilidad */
--primary-blue:      #2563EB;    /* Acción, profesionalismo */
--primary-white:     #FFFFFF;    /* Limpieza, claridad */

/* === COLORES DE ESTADO (Semánticos) === */
--success-green:     #10B981;    /* Pagado, válido, firmado */
--warning-amber:     #F59E0B;    /* Pendiente, atención */
--error-red:         #EF4444;    /* Vencido, error, urgente */
--info-blue:         #3B82F6;    /* Informativo */

/* === NEUTROS === */
--gray-50:           #F9FAFB;    /* Fondo principal */
--gray-100:          #F3F4F6;    /* Fondo secundario */
--gray-200:          #E5E7EB;    /* Bordes suaves */
--gray-400:          #9CA3AF;    /* Texto secundario */
--gray-600:          #4B5563;    /* Texto normal */
--gray-900:          #111827;    /* Texto principal */

/* === ACENTOS ESPECIALES === */
--gold-seal:         #D4AF37;    /* Sello de firma digital */
--secure-gradient:   linear-gradient(135deg, #1A2B4A 0%, #2563EB 100%);
```

### 1.3 Tipografía

```css
/* === SISTEMA TIPOGRÁFICO === */

/* Fuente principal - Legibilidad máxima */
--font-primary: 'Inter', -apple-system, BlinkMacSystemFont, sans-serif;

/* Fuente para números/datos financieros - Monoespaciada */
--font-mono: 'JetBrains Mono', 'SF Mono', monospace;

/* === ESCALA === */
--text-xs:    0.75rem;   /* 12px - Etiquetas pequeñas */
--text-sm:    0.875rem;  /* 14px - Texto secundario */
--text-base:  1rem;      /* 16px - Texto normal */
--text-lg:    1.125rem;  /* 18px - Subtítulos */
--text-xl:    1.25rem;   /* 20px - Títulos de sección */
--text-2xl:   1.5rem;    /* 24px - Títulos de página */
--text-3xl:   1.875rem;  /* 30px - KPIs */
--text-4xl:   2.25rem;   /* 36px - Números destacados */

/* === PESOS === */
--font-normal:    400;
--font-medium:    500;
--font-semibold:  600;
--font-bold:      700;
```

### 1.4 Espaciado y Grid

```css
/* === SISTEMA DE ESPACIADO (8px base) === */
--space-1:  0.25rem;   /* 4px */
--space-2:  0.5rem;    /* 8px */
--space-3:  0.75rem;   /* 12px */
--space-4:  1rem;      /* 16px */
--space-5:  1.25rem;   /* 20px */
--space-6:  1.5rem;    /* 24px */
--space-8:  2rem;      /* 32px */
--space-10: 2.5rem;    /* 40px */
--space-12: 3rem;      /* 48px */

/* === RADIOS DE BORDE === */
--radius-sm:  0.375rem;  /* 6px - Inputs */
--radius-md:  0.5rem;    /* 8px - Botones */
--radius-lg:  0.75rem;   /* 12px - Tarjetas */
--radius-xl:  1rem;      /* 16px - Modales */
--radius-full: 9999px;   /* Píldoras, avatares */
```

---

## 2. MÓDULO DE ACCESO — Login Híbrido 2FA

### 2.1 Flujo Completo de Autenticación

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     FLUJO DE LOGIN HÍBRIDO                              │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  [PC - Paso 1]          [Servidor]           [Móvil - Paso 2]          │
│       │                     │                      │                    │
│       │  1. Email/Usuario   │                      │                    │
│       │ ─────────────────►  │                      │                    │
│       │                     │                      │                    │
│       │                     │  2. Push + Challenge │                    │
│       │                     │ ────────────────────►│                    │
│       │                     │                      │                    │
│       │  3. "Esperando..."  │                      │ 3. Notificación    │
│       │◄─────────────────── │                      │    recibida        │
│       │                     │                      │                    │
│       │     [WebSocket      │                      │ 4. Usuario abre    │
│       │      abierto]       │                      │    app + Biometría │
│       │                     │                      │                    │
│       │                     │  5. Token firmado    │                    │
│       │                     │◄────────────────────│                    │
│       │                     │                      │                    │
│       │  6. Sesión activa   │                      │                    │
│       │◄─────────────────── │                      │                    │
│       │                     │                      │                    │
│   [Dashboard]               │                      │                    │
│                                                                         │
│  ⏱️ TTL: 60 segundos máximo para completar el flujo                    │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.2 Pantalla de Login (PC) — Estado Inicial

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│                                                                         │
│                          ┌──────────────┐                               │
│                          │              │                               │
│                          │   VERIDICO   │                               │
│                          │     LOGO     │                               │
│                          │              │                               │
│                          └──────────────┘                               │
│                                                                         │
│                    Facturación Legal y Segura                           │
│                                                                         │
│                                                                         │
│              ┌─────────────────────────────────────────┐                │
│              │                                         │                │
│              │  📧  tu@email.com                       │                │
│              │                                         │                │
│              └─────────────────────────────────────────┘                │
│                                                                         │
│              ┌─────────────────────────────────────────┐                │
│              │                                         │                │
│              │           Continuar con mi móvil        │                │
│              │                  📱                     │                │
│              └─────────────────────────────────────────┘                │
│                        Botón Azul Primary                               │
│                                                                         │
│                                                                         │
│              ─────────────────────────────────────────                  │
│                                                                         │
│              🔒 Tus datos nunca salen de tu ordenador                   │
│                 Certificado digital protegido localmente                │
│                                                                         │
│                                                                         │
│              ¿Primera vez? Configurar acceso seguro →                   │
│                                                                         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.3 Pantalla de Login (PC) — Estado "Esperando"

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│                                                                         │
│                          ┌──────────────┐                               │
│                          │   VERIDICO   │                               │
│                          └──────────────┘                               │
│                                                                         │
│                                                                         │
│                    ┌───────────────────────┐                            │
│                    │                       │                            │
│                    │      ◯ ◯ ◯            │  ← Animación de pulso      │
│                    │    ╱       ╲          │    (ondas expandiéndose)   │
│                    │   ◯   📱    ◯         │                            │
│                    │    ╲       ╱          │                            │
│                    │      ◯ ◯ ◯            │                            │
│                    │                       │                            │
│                    └───────────────────────┘                            │
│                                                                         │
│                                                                         │
│                    Esperando confirmación...                            │
│                                                                         │
│                    Abre la app Veridico en tu móvil                     │
│                    y confirma con tu huella o rostro                    │
│                                                                         │
│                                                                         │
│                    ┌─────────────────────────┐                          │
│                    │  ████████████░░░░░░░░░  │  45s restantes           │
│                    └─────────────────────────┘                          │
│                                                                         │
│                                                                         │
│                    ¿No recibiste la notificación?                       │
│                    Reenviar  ·  Usar código manual                      │
│                                                                         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.4 Pantalla Móvil — Push Notification + Confirmación

```
┌─────────────────────────┐
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  9:41  │
├─────────────────────────┤
│                         │
│  ┌───────────────────┐  │
│  │ 🔐 VERIDICO       │  │  ← Push Notification
│  │                   │  │
│  │ Solicitud de      │  │
│  │ acceso desde PC   │  │
│  │                   │  │
│  │ Madrid, España    │  │
│  │ Chrome · Windows  │  │
│  │                   │  │
│  │ Hace 3 segundos   │  │
│  └───────────────────┘  │
│                         │
└────────���────────────────┘

        ↓ Al tocar ↓

┌─────────────────────────┐
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  9:41  │
├─────────────────────────┤
│                         │
│      ┌─────────┐        │
│      │ VERIDICO│        │
│      └─────────┘        │
│                         │
│   Confirmar acceso a    │
│        tu cuenta        │
│                         │
│  ┌───────────────────┐  │
│  │                   │  │
│  │   🖥️  Windows PC  │  │
│  │                   │  │
│  │   📍 Madrid       │  │
│  │   🕐 Ahora mismo  │  │
│  │                   │  │
│  └───────────────────┘  │
│                         │
│  ┌───────────────────┐  │
│  │                   │  │
│  │    👆 Confirmar   │  │  ← Requiere biometría
│  │    con tu huella  │  │
│  │                   │  │
│  └───────────────────┘  │
│     Botón Verde         │
│                         │
│  ┌───────────────────┐  │
│  │   ✕ No soy yo     │  │  ← Botón secundario
│  └───────────────────┘  │
│                         │
│                         │
└─────────────────────────┘
```

### 2.5 Pantalla de Login (PC) — Estado "Confirmado"

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│                                                                         │
│                                                                         │
│                                                                         │
│                                                                         │
│                          ┌──────────────┐                               │
│                          │              │                               │
│                          │      ✓       │  ← Check animado              │
│                          │              │    (círculo que se completa   │
│                          └──────────────┘     y aparece el check)       │
│                                                                         │
│                                                                         │
│                         ¡Acceso confirmado!                             │
│                                                                         │
│                      Cargando tu escritorio...                          │
│                                                                         │
│                                                                         │
│                                                                         │
│                                                                         │
│                                                                         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘

   [Transición suave de 800ms hacia el Dashboard]
```

### 2.6 Setup Inicial — Emparejamiento QR (Primera Vez)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│         Paso 1 de 3                                    ○ ○ ○            │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│                                                                         │
│                    Conecta tu móvil de forma segura                     │
│                                                                         │
│                                                                         │
│       ┌─────────────────────┐          ┌─────────────────────┐          │
│       │                     │          │                     │          │
│       │    ┌───────────┐    │          │   1. Descarga la    │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │      app Veridico   │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │      Authenticator  │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │                     │          │
│       │    │ ▓▓ QR  ▓▓ │    │          │   2. Abre la app    │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │      y escanea      │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │      este código    │          │
│       │    │ ▓▓▓▓▓▓▓▓▓ │    │          │                     │          │
│       │    └───────────┘    │          │   3. Configura tu   │          │
│       │                     │          │      huella o Face  │          │
│       └─────────────────────┘          └─────────────────────┘          │
│                                                                         │
│                                                                         │
│       ┌──────────────────────────────────────────────────────┐          │
│       │  📱 App Store        📱 Google Play                  │          │
│       └──────────────────────────────────────────────────────┘          │
│                                                                         │
│                                                                         │
│       Código expira en: 4:32                                            │
│                                                                         │
│                                                                         │
│       ─────────────────────────────────────────────────────────         │
│       ¿Problemas? Contacta soporte: ayuda@veridico.es                   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.7 Mensajes de Error y Estados Especiales

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     MENSAJES DE ESTADO                                  │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ❌ TIMEOUT (60s expirados)                                             │
│  ┌───────────────────────────────────────────────────────────┐          │
│  │                                                           │          │
│  │  ⏱️  La solicitud ha expirado                             │          │
│  │                                                           │          │
│  │  No recibimos confirmación de tu móvil a tiempo.          │          │
│  │  Esto puede pasar si:                                     │          │
│  │                                                           │          │
│  │  • Tu móvil no tiene conexión a Internet                  │          │
│  │  • Las notificaciones están desactivadas                  │          │
│  │  • La app Veridico no está instalada                      │          │
│  │                                                           │          │
│  │  ┌─────────────────┐  ┌─────────────────┐                 │          │
│  │  │  Reintentar     │  │  Usar código    │                 │          │
│  │  └─────────────────┘  └─────────────────┘                 │          │
│  │                                                           │          │
│  └───────────────────────────────────────────────────────────┘          │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  🚫 ACCESO DENEGADO (Usuario tocó "No soy yo" en móvil)                 │
│  ┌───────────────────────────────────────────────────────────┐          │
│  │                                                           │          │
│  │  🛡️  Acceso bloqueado por seguridad                       │          │
│  │                                                           │          │
│  │  Se rechazó la solicitud de acceso desde el móvil         │          │
│  │  vinculado a esta cuenta.                                 │          │
│  │                                                           │          │
│  │  Si fuiste tú quien intentó acceder, vuelve a             │          │
│  │  intentarlo. Si no reconoces este intento, tu cuenta      │          │
│  │  está segura.                                             │          │
│  │                                                           │          │
│  │  ┌─────────────────────────────────────┐                  │          │
│  │  │     Volver a intentar               │                  │          │
│  │  └─────────────────────────────────────┘                  │          │
│  │                                                           │          │
│  └───────────────────────────────────────────────────────────┘          │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  📵 SIN CONEXIÓN                                                        │
│  ┌───────────────────────────────────────────────────────────┐          │
│  │                                                           │          │
│  │  📡  Sin conexión a Internet                              │          │
│  │                                                           │          │
│  │  Veridico necesita Internet para verificar tu identidad   │          │
│  │  de forma segura. Una vez dentro, podrás trabajar         │          │
│  │  sin conexión.                                            │          │
│  │                                                           │          │
│  │  Comprueba tu conexión WiFi o datos móviles.              │          │
│  │                                                           │          │
│  │  ┌─────────────────────────────────────┐                  │          │
│  │  │     Reintentar conexión             │                  │          │
│  │  └─────────────────────────────────────┘                  │          │
│  │                                                           │          │
│  └───────────────────────────────────────────────────────────┘          │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. DASHBOARD PRINCIPAL — "La Regla de los 3 Niveles"

### 3.1 Layout General

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│ ┌─────────┐                                                    🔍  🔔  👤      │
│ │ VERIDICO│            Buscar facturas, clientes...                Juan García │
│ └─────────┘                                                                     │
├──────────────┬──────────────────────────────────────────────────────────────────┤
│              │                                                                  │
│  📊 Panel    │   NIVEL A — KPIs (Responde: "¿Cómo va mi negocio?")             │
│              │   ┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐│
│  ────────    │   │ Facturado        │ │ Pendiente cobro  │ │ IVA acumulado    ││
│              │   │ este mes         │ │                  │ │ este trimestre   ││
│  📄 Ventas   │   │                  │ │                  │ │                  ││
│    ├ Facturas│   │   €12.450        │ │    €3.200        │ │    €2.614        ││
│    └ Presup. │   │   ↑ 23% vs ant.  │ │    ⚠️ 2 vencidas │ │    Q1 2026       ││
│              │   │                  │ │                  │ │                  ││
│  📥 Compras  │   └──────────────────┘ └──────────────────┘ └──────────────────┘│
│              │                                                                  │
│  👥 Contactos│   ──────────────────────────────────────────────────────────────│
│              │                                                                  │
│  📈 Informes │   NIVEL B — Acción Principal (El "Héroe")                       │
│              │   ┌────────────────────────────────────────────────────────────┐│
│  ────────    │   │                                                            ││
│              │   │           ┌────────────────────────┐                       ││
│  ⚙️ Ajustes  │   │           │                        │                       ││
│              │   │           │   ➕  Nueva Factura    │  ← Botón prominente   ││
│              │   │           │                        │     (Grande, azul)    ││
│              │   │           └────────────────────────┘                       ││
│              │   │                                                            ││
│              │   │    ┌─────────────┐      ┌─────────────┐                    ││
│              │   │    │ + Cliente   │      │ + Gasto     │   ← Secundarios    ││
│              │   │    └─────────────┘      └─────────────┘                    ││
│              │   │                                                            ││
│              │   └────────────────────────────────────────────────────────────┘│
│              │                                                                  │
│  ────────    │   ──────────────────────────────────────────────────────────────│
│              │                                                                  │
│  🔒 Estado   │   NIVEL C — Contexto (Actividad Reciente + Alertas)             │
│   Certificado│   ┌────────────────────────────────────────────────────────────┐│
│   ● Activo   │   │                                                            ││
│              │   │  Actividad reciente                              Ver todo →││
│              │   │                                                            ││
│              │   │  ┌────────────────────────────────────────────────────┐   ││
│              │   │  │ 🟢 A/2026/0034  │ Bar Manolo S.L.    │    €847,00 │   ││
│              │   │  │    Cobrada      │ Hace 2 horas        │            │   ││
│              │   │  └────────────────────────────────────────────────────┘   ││
│              │   │  ┌────────────────────────────────────────────────────┐   ││
│              │   │  │ 🔴 A/2026/0029  │ Tech Solutions     │  €2.100,00 │   ││
│              │   │  │    Vencida      │ Vencida hace 5 días │            │   ││
│              │   │  └────────────────────────────────────────────────────┘   ││
│              │   │  ┌────────────────────────────────────────────────────┐   ││
│              │   │  │ ⚪ A/2026/0033  │ María López        │    €150,00 │   ││
│              │   │  │    Enviada      │ Ayer               │            │   ││
│              │   │  └────────────────────────────────────────────────────┘   ││
│              │   │                                                            ││
│              │   └────────────────────────────────────────────────────────────┘│
│              │                                                                  │
│              │   ┌────────────────────────────────────────────────────────────┐│
│              │   │ ⚠️  Tu certificado digital caduca en 18 días    Renovar → ││
│              │   └────────────────────────────────────────────────────────────┘│
│              │                                                                  │
└──────────────┴──────────────────────────────────────────────────────────────────┘
```

### 3.2 Componentes del Dashboard

#### Tarjeta KPI

```
┌─────────────────────────────┐
│                             │
│  Facturado este mes         │  ← Label (text-sm, gray-500)
│                             │
│  €12.450,00                 │  ← Valor (text-3xl, font-bold, gray-900)
│                             │
│  ↑ 23% vs mes anterior      │  ← Comparativa (text-sm, success-green)
│                             │
└─────────────────────────────┘

/* Variantes de estado */
↑ Positivo  → Verde (#10B981)
↓ Negativo  → Rojo (#EF4444)
→ Neutral   → Gris (#6B7280)

/* Estilos */
- Background: white
- Border: 1px solid gray-200
- Border-radius: radius-lg (12px)
- Padding: space-6 (24px)
- Shadow: shadow-sm
```

#### Tarjeta de Factura (Lista)

```
┌─────────────────────────────────────────────────────────────────────┐
│  🟢                                                                 │
│  ├── A/2026/0034                    Bar Manolo S.L.                │
│  │   Cobrada                        Hace 2 horas           €847,00 │
│  │                                                                  │
└─────────────────────────────────────────────────────────────────────┘

Estados y colores:
  🟢 Cobrada   → success-green (#10B981) + fondo verde muy claro
  🟡 Pendiente → warning-amber (#F59E0B) + fondo ámbar muy claro
  🔴 Vencida   → error-red (#EF4444) + fondo rojo muy claro
  ⚪ Enviada   → gray-400 + sin fondo especial
  ✏️ Borrador  → gray-300 + borde punteado
```

---

## 4. BUSCADOR GLOBAL — "Command Center"

### 4.1 Estado Inactivo (Top Bar)

```
┌─────────────────────────────────────────────────────────────────────┐
│  🔍  Buscar facturas, clientes...                    ⌘K             │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.2 Estado Activo (Modal Overlay)

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                                                                 │
│                                                                                 │
│       ┌─────────────────────────────────────────────────────────────────┐       │
│       │  🔍  Juan                                                    ✕  │       │
│       ├─────────────────────────────────────────────────────────────────┤       │
│       │                                                                 │       │
│       │  CLIENTES                                                       │       │
│       │  ┌─────────────────────────────────────────────────────────┐   │       │
│       │  │  👤  Juan García Martínez                               │   │       │
│       │  │      B87654321 · 3 facturas                             │   │       │
│       │  └─────────────────────────────────────────────────────────┘   │       │
│       │  ┌─────────────────────────────────────────────────────────┐   │       │
│       │  │  👤  Restaurante Casa Juan S.L.                         │   │       │
│       │  │      B12345678 · 12 facturas                            │   │       │
│       │  └─────────────────────────────────────────────────────────┘   │       │
│       │                                                                 │       │
│       │  FACTURAS                                                       │       │
│       │  ┌─────────────────────────────────────────────────────────┐   │       │
│       │  │  📄  A/2026/0012                         €450,00        │   │       │
│       │  │      Juan García · 15 ene 2026                          │   │       │
│       │  └─────────────────────────────────────────────────────────┘   │       │
│       │                                                                 │       │
│       │  ─────────────────────────────────────────────────────────────│       │
│       │  💡 Tip: Usa ↑↓ para navegar, Enter para seleccionar          │       │
│       │                                                                 │       │
│       └─────────────────────────────────────────────────────────────────┘       │
│                                                                                 │
│                    [ Fondo oscurecido con blur ]                                │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

---

## 5. EXPERIENCIA DE FACTURACIÓN — El Core

### 5.1 Formulario de Nueva Factura

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                                                                 │
│  ← Volver                        Nueva Factura                                  │
│                                                                                 │
├─────────────────────────────────────────────────────────────────────────────────┤
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │  DATOS DEL CLIENTE                                        + Nuevo       │   │
│  │                                                                         │   │
│  │  ┌──────────────────────────────────────────────────────────────────┐  │   │
│  │  │  🔍  Buscar cliente por nombre o NIF...                          │  │   │
│  │  └──────────────────────────────────────────────────────────────────┘  │   │
│  │                                                                         │   │
│  │  ┌─────────────────────────────────────────────────────────────────┐   │   │
│  │  │  👤  Bar Manolo S.L.                              ✓ Seleccionado│   │   │
│  │  │      B12345678                                                   │   │   │
│  │  │      Calle Mayor 45, 28001 Madrid                               │   │   │
│  │  └─────────────────────────────────────────────────────────────────┘   │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │  CONCEPTOS                                                              │   │
│  │                                                                         │   │
│  │  ┌──────────────────────────────────────────────────────────────────┐  │   │
│  │  │  Descripción                    Cantidad    Precio      Total    │  │   │
│  │  ├──────────────────────────────────────────────────────────────────┤  │   │
│  │  │  Servicio de consultoría IT         10      €100,00    €1.000,00 │  │   │
│  │  │  ──────────────────────────────────────────────────────────────  │  │   │
│  │  │  Mantenimiento mensual               1      €200,00      €200,00 │  │   │
│  │  │  ──────────────────────────────────────────────────────────────  │  │   │
│  │  │                                                                  │  │   │
│  │  │  + Añadir línea                                                  │  │   │
│  │  │                                                                  │  │   │
│  │  └──────────────────────────────────────────────────────────────────┘  │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │                                             Base imponible   €1.200,00  │   │
│  │                                             IVA 21%            €252,00  │   │
│  │                                             ─────────────────────────── │   │
│  │                                             TOTAL            €1.452,00  │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │   ┌──────────────┐                  ┌────────────────────────────────┐  │   │
│  │   │              │                  │                                │  │   │
│  │   │  Guardar     │                  │   🔏  FIRMAR Y EMITIR         │  │   │
│  │   │  borrador    │                  │                                │  │   │
│  │   │              │                  │   La factura se firmará con    │  │   │
│  │   └──────────────┘                  │   tu certificado digital       │  │   │
│  │    Botón secundario                 │                                │  │   │
│  │                                     └────────────────────────────────┘  │   │
│  │                                      Botón primario (grande, azul)      │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 5.2 Animación de Firma — "El Sello Digital"

Al pulsar "FIRMAR Y EMITIR", se activa una secuencia visual de 3 segundos:

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                                                                 │
│                                                                                 │
│                    ┌───────────────────────────────────────┐                    │
│                    │                                       │                    │
│                    │                                       │                    │
│                    │           FASE 1 (0-1s)               │                    │
│                    │                                       │                    │
│                    │        ┌─────────────────┐            │                    │
│                    │        │                 │            │                    │
│                    │        │    🔐           │            │                    │
│                    │        │   Candado       │            │                    │
│                    │        │   animándose    │            │                    │
│                    │        │   (cerrándose)  │            │                    │
│                    │        │                 │            │                    │
│                    │        └─────────────────┘            │                    │
│                    │                                       │                    │
│                    │       Firmando documento...           │                    │
│                    │                                       │                    │
│                    └───────────────────────────────────────┘                    │
│                                                                                 │
│                                                                                 │
│                    ┌───────────────────────────────────────┐                    │
│                    │                                       │                    │
│                    │           FASE 2 (1-2s)               │                    │
│                    │                                       │                    │
│                    │        ┌─────────────────┐            │                    │
│                    │        │                 │            │                    │
│                    │        │    ████████     │  ← Sello   │                    │
│                    │        │    ██    ██     │    lacrado │                    │
│                    │        │    ██ ✓  ██     │    bajando │                    │
│                    │        │    ██    ██     │            │                    │
│                    │        │    ████████     │            │                    │
│                    │        │                 │            │                    │
│                    │        └─────────────────┘            │                    │
│                    │                                       │                    │
│                    │      Aplicando sello digital...       │                    │
│                    │                                       │                    │
│                    └───────────────────────────────────────┘                    │
│                                                                                 │
│                                                                                 │
│                    ┌───────────────────────────────────────┐                    │
│                    │                                       │                    │
│                    │           FASE 3 (2-3s)               │                    │
│                    │                                       │                    │
│                    │        ┌─────────────────┐            │                    │
│                    │        │                 │            │                    │
│                    │        │       ✓         │  ← Check   │                    │
│                    │        │                 │    verde   │                    │
│                    │        │   COMPLETADO    │    con     │                    │
│                    │        │                 │    confeti │                    │
│                    │        └─────────────────┘            │                    │
│                    │                                       │                    │
│                    │  ¡Factura firmada correctamente!      │                    │
│                    │                                       │                    │
│                    │  Número: A/2026/0035                  │                    │
│                    │                                       │                    │
│                    └───────────────────────────────────────┘                    │
│                                                                                 │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 5.3 Vista de Factura Firmada — Con Sello de Validez

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                                                                 │
│  ← Volver                     Factura A/2026/0035              📤 📄 ⋯         │
│                                                       Enviar  PDF  Más         │
├─────────────────────────────────────────────────────────────────────────────────┤
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │  ┌─────────────────────────────────────────────────────────────────┐   │   │
│  │  │                                                                 │   │   │
│  │  │                        FACTURA                                  │   │   │
���  │  │                                                                 │   │   │
│  │  │  Tu Empresa S.L.                         Nº: A/2026/0035       │   │   │
│  │  │  B12345678                               Fecha: 26/01/2026     │   │   │
│  │  │  Calle Principal 123                                           │   │   │
│  │  │  28001 Madrid                                                  │   │   │
│  │  │                                                                 │   │   │
│  │  │  ─────────────────────────────────────────────────────────────│   │   │
│  │  │                                                                 │   │   │
│  │  │  CLIENTE:                                                       │   │   │
│  │  │  Bar Manolo S.L.                                               │   │   │
│  │  │  B87654321                                                      │   │   │
│  │  │  Calle Mayor 45, 28001 Madrid                                  │   │   │
│  │  │                                                                 │   │   │
│  │  │  ─────────────────────────────────────────────────────────────│   │   │
│  │  │                                                                 │   │   │
│  │  │  Descripción                    Cantidad    Precio      Total  │   │   │
│  │  │  Servicio de consultoría IT         10      €100,00  €1.000,00 │   │   │
│  │  │  Mantenimiento mensual               1      €200,00    €200,00 │   │   │
│  │  │                                                                 │   │   │
│  │  │  ─────────────────────────────────────────────────────────────│   │   │
│  │  │                                                                 │   │   │
│  │  │                                  Base imponible      €1.200,00 │   │   │
│  │  │                                  IVA 21%               €252,00 │   │   │
│  │  │                                  ───────────────────────────── │   │   │
│  │  │                                  TOTAL               €1.452,00 │   │   │
│  │  │                                                                 │   │   │
│  │  │  ─────────────────────────────────────────────────────────────│   │   │
│  │  │                                                                 │   │   │
│  │  │   ┌─────────────────────────────────────────────────────────┐ │   │   │
│  │  │   │                                                         │ │   │   │
│  │  │   │  ✓ FIRMADO DIGITALMENTE                                │ │   │   │
│  │  │   │                                                         │ │   │   │
│  │  │   │  Certificado: Tu Empresa S.L. (FNMT)                   │ │   │   │
│  │  │   │  Fecha firma: 26/01/2026 15:32:18 CET                  │ │   │   │
│  │  │   │  Hash: 8f14e45f...                                      │ │   │   │
│  │  │   │                                                         │ │   │   │
│  │  │   │  ┌──────────┐                                          │ │   │   │
│  │  │   │  │ ▓▓▓▓▓▓▓▓ │  Código QR                               │ │   │   │
│  │  │   │  │ ▓▓ QR ▓▓ │  de verificación                         │ │   │   │
│  │  │   │  │ ▓▓▓▓▓▓▓▓ │                                          │ │   │   │
│  │  │   │  └──────────┘                                          │ │   │   │
│  │  │   │                                                         │ │   │   │
│  │  │   └─────────────────────────────────────────────────────────┘ │   │   │
│  │  │                                                                 │   │   │
│  │  │   Sello dorado con borde verde - Transmite legalidad           │   │   │
│  │  │                                                                 │   │   │
│  │  └─────────────────────────────────────────────────────────────────┘   │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                                                                         │   │
│  │  Estado: 🟢 Firmada y lista para enviar                                │   │
│  │                                                                         │   │
│  │  ┌───────────────────────┐   ┌───────────────────────┐                 │   │
│  │  │   📧 Enviar al        │   │   📄 Descargar PDF    │                 │   │
│  │  │      cliente          │   │                       │                 │   │
│  │  └───────────────────────┘   └───────────────────────┘                 │   │
│  │                                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

---

## 6. INDICADOR DE CERTIFICADO — Estado Siempre Visible

### 6.1 Estados del Certificado

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  ESTADOS DEL CERTIFICADO DIGITAL                                        │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  🟢 ACTIVO (Normal)                                                     │
│  ┌───────────────────────────────┐                                      │
│  │  🔒  Certificado activo       │                                      │
│  │      Válido hasta: 15/06/2027 │                                      │
│  └───────────────────────────────┘                                      │
│  Color: success-green                                                   │
│  Tooltip: "Tu certificado está listo para firmar facturas"              │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  🟡 PRÓXIMO A CADUCAR (< 30 días)                                       │
│  ┌───────────────────────────────┐                                      │
│  │  ⚠️  Certificado              │                                      │
│  │      Caduca en 18 días        │                                      │
│  └───────────────────────────────┘                                      │
│  Color: warning-amber                                                   │
│  Acción: Muestra alerta prominente + enlace "Renovar"                   │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  🔴 CADUCADO                                                            │
│  ┌───────────────────────────────┐                                      │
│  │  ❌  Certificado caducado     │                                      │
│  │      No puedes firmar         │                                      │
│  └───────────────────────────────┘                                      │
│  Color: error-red                                                       │
│  Acción: Bloquea "Firmar y Emitir", muestra modal de renovación         │
│                                                                         │
│  ──────────────────────────────────────────────────────────────────────│
│                                                                         │
│  ⚪ NO CONFIGURADO                                                      │
│  ┌───────────────────────────────┐                                      │
│  │  🔓  Sin certificado          │                                      │
│  │      Configurar ahora →       │                                      │
│  └───────────────────────────────┘                                      │
│  Color: gray-400                                                        │
│  Acción: Inicia wizard de configuración de certificado                  │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 6.2 Modal de Configuración de Certificado

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                                                                 │
│                    ┌─────────────────────────────────────────┐                  │
│                    │                                    ✕    │                  │
│                    │                                         │                  │
│                    │     🔐  Configurar Certificado Digital  │                  │
│                    │                                         │                  │
│                    │     Tu certificado es la firma legal    │                  │
│                    │     de tu empresa. Se guarda de forma   │                  │
│                    │     segura SOLO en tu ordenador.        │                  │
│                    │                                         │                  │
│                    │     ┌───────────────────────────────┐   │                  │
│                    │     │                               │   │                  │
│                    │     │   📁  Seleccionar archivo     │   │                  │
│                    │     │      .p12 o .pfx              │   │                  │
│                    │     │                               │   │                  │
│                    │     │   Arrastra aquí tu archivo    │   │                  │
│                    │     │   de certificado              │   │                  │
│                    │     │                               │   │                  │
│                    │     └───────────────────────────────┘   │                  │
│                    │                                         │                  │
│                    │     Contraseña del certificado:         │                  │
│                    │     ┌───────────────────────────────┐   │                  │
│                    │     │  ••••••••••                 👁 │   │                  │
│                    │     └───────────────────────────────┘   │                  │
│                    │                                         │                  │
│                    │     ☑️  Recordar contraseña (cifrada)   │                  │
│                    │                                         │                  │
│                    │     ┌───────────────────────────────┐   │                  │
│                    │     │                               │   │                  │
│                    │     │       Cargar certificado      │   │                  │
│                    │     │                               │   │                  │
│                    │     └───────────────────────────────┘   │                  │
│                    │                                         │                  │
│                    │     ───────────────────────────────────│                  │
│                    │     🔒 Seguridad: Tu certificado nunca  │                  │
│                    │        sale de este ordenador. Nosotros │                  │
│                    │        no tenemos acceso a él.          │                  │
│                    │                                         │                  │
│                    │     ¿No tienes certificado?             │                  │
│                    │     Solicítalo en la FNMT →             │                  │
│                    │                                         │                  │
│                    └─────────────────────────────────────────┘                  │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

---

## 7. COMPONENTES UI — Biblioteca de Elementos

### 7.1 Botones

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  BOTONES — SISTEMA                                                      │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  PRIMARY (Acción principal)                                             │
│  ┌────────────────────────────┐                                         │
│  │     Firmar y Emitir        │                                         │
│  └────────────────────────────┘                                         │
│  Background: primary-blue (#2563EB)                                     │
│  Text: white                                                            │
│  Border-radius: 8px                                                     │
│  Padding: 12px 24px                                                     │
│  Font-weight: 600                                                       │
│  Hover: Más oscuro (#1D4ED8) + sombra                                   │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  SECONDARY (Acción alternativa)                                         │
│  ┌────────────────────────────┐                                         │
│  │     Guardar borrador       │                                         │
│  └────────────────────────────┘                                         │
│  Background: white                                                      │
│  Border: 1px solid gray-300                                             │
│  Text: gray-700                                                         │
│  Hover: gray-50 background                                              │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  DANGER (Acción destructiva)                                            │
│  ┌────────────────────────────┐                                         │
│  │     Anular factura         │                                         │
│  └────────────────────────────┘                                         │
│  Background: error-red (#EF4444)                                        │
│  Text: white                                                            │
│  Uso: Siempre con confirmación previa                                   │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  GHOST (Mínimo impacto visual)                                          │
│  ┌────────────────────────────┐                                         │
│  │     ← Volver               │                                         │
│  └────────────────────────────┘                                         │
│  Background: transparent                                                │
│  Text: gray-600                                                         │
│  Hover: gray-100 background                                             │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 7.2 Inputs

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  INPUTS — SISTEMA                                                       │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  TEXT INPUT (Normal)                                                    │
│                                                                         │
│  Nombre del cliente                        ← Label (above)              │
│  ┌────────────────────────────────────┐                                 │
│  │  Bar Manolo S.L.                   │                                 │
│  └────────────────────────────────────┘                                 │
│  Border: 1px solid gray-300                                             │
│  Border-radius: 6px                                                     │
│  Padding: 10px 12px                                                     │
│  Focus: border primary-blue + ring                                      │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  TEXT INPUT (Con error)                                                 │
│                                                                         │
│  NIF/CIF *                                                              │
│  ┌────────────────────────────────────┐                                 │
│  │  12345                             │   ← Borde rojo                  │
│  └────────────────────────────────────┘                                 │
│  ⚠️ El NIF debe tener 9 caracteres        ← Mensaje error (rojo)        │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  SEARCH INPUT                                                           │
│                                                                         │
│  ┌────────────────────────────────────┐                                 │
│  │  🔍  Buscar cliente...             │                                 │
│  └────────────────────────────────────┘                                 │
│  Background: gray-50                                                    │
│  Icon: gray-400                                                         │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  NUMBER INPUT (Moneda)                                                  │
│                                                                         │
│  Precio unitario                                                        │
│  ┌────────────────────────────────────┐                                 │
│  │  €  │         100,00               │                                 │
│  └────────────────────────────────────┘                                 │
│  Prefix: € en gris, separado                                            │
│  Font: monospace para números                                           │
│  Text-align: right                                                      │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 7.3 Tarjetas

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  TARJETAS — SISTEMA                                                     │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  CARD BÁSICA                                                            │
│  ┌─────────────────────────────────────────────┐                        │
│  │                                             │                        │
│  │   Contenido de la tarjeta                   │                        │
│  │                                             │                        │
│  └─────────────────────────────────────────────┘                        │
│  Background: white                                                      │
│  Border: 1px solid gray-200                                             │
│  Border-radius: 12px                                                    │
│  Shadow: 0 1px 3px rgba(0,0,0,0.1)                                      │
│  Padding: 24px                                                          │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  CARD INTERACTIVA (Hover)                                               │
│  ┌─────────────────────────────────────────────┐                        │
│  │  ↗                                          │  ← Icono de acción     │
│  │   Factura A/2026/0035                       │                        │
│  │   Bar Manolo S.L.                           │                        │
│  │                                             │                        │
│  └─────────────────────────────────────────────┘                        │
│  Hover: Shadow más pronunciada + cursor pointer                         │
│  Transition: 150ms ease                                                 │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  CARD CON ESTADO                                                        │
│  ┌─────────────────────────────────────────────┐                        │
│  │ 🟢                                          │  ← Indicador de estado │
│  │  ├── A/2026/0034                            │                        │
│  │  │   Cobrada                                │                        │
│  └─────────────────────────────────────────────┘                        │
│  Left-border: 4px solid [color-estado]                                  │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 7.4 Alertas y Toasts

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  ALERTAS — SISTEMA                                                      │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  SUCCESS TOAST (Esquina superior derecha, auto-dismiss 5s)              │
│  ┌─────────────────────────────────────────────┐                        │
│  │  ✓  Factura firmada correctamente       ✕   │                        │
│  │     A/2026/0035 · €1.452,00                 │                        │
│  └─────────────────────────────────────────────┘                        │
│  Background: success-green-50                                           │
│  Border-left: 4px solid success-green                                   │
│  Icon: Check verde                                                      │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  ERROR TOAST                                                            │
│  ┌─────────────────────────────────────────────┐                        │
│  │  ✕  Error al firmar                     ✕   │                        │
│  │     El certificado ha caducado              │                        │
│  └─────────────────────────────────────────────┘                        │
│  Background: error-red-50                                               │
│  Border-left: 4px solid error-red                                       │
│                                                                         │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━ │
│                                                                         │
│  WARNING BANNER (Inline, persistente)                                   │
│  ┌─────────────────────────────────────────────────────────────────┐    │
│  │  ⚠️  Tu certificado digital caduca en 18 días       Renovar →  │    │
│  └─────────────────────────────────────────────────────────────────┘    │
│  Background: warning-amber-50                                           │
│  Border: 1px solid warning-amber-200                                    │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 8. COPYWRITING — MENSAJES DEL SISTEMA

### 8.1 Mensajes de Login

| Situación | Mensaje |
|-----------|---------|
| **Esperando confirmación** | "Esperando confirmación... Abre la app Veridico en tu móvil y confirma con tu huella o rostro" |
| **Timeout 60s** | "La solicitud ha expirado. No recibimos confirmación de tu móvil a tiempo." |
| **Acceso denegado** | "Acceso bloqueado por seguridad. Se rechazó la solicitud desde el móvil vinculado." |
| **Sin conexión** | "Sin conexión a Internet. Veridico necesita Internet para verificar tu identidad." |
| **Éxito** | "¡Acceso confirmado! Cargando tu escritorio..." |

### 8.2 Mensajes de Facturación

| Situación | Mensaje |
|-----------|---------|
| **Firmando** | "Firmando documento..." → "Aplicando sello digital..." → "¡Factura firmada correctamente!" |
| **Error de firma** | "Error al firmar: [razón]. Tu certificado puede estar caducado o dañado." |
| **Sin certificado** | "No tienes un certificado digital configurado. Lo necesitas para firmar facturas legalmente." |
| **Factura guardada** | "Borrador guardado. Recuerda firmarlo antes de enviarlo al cliente." |

### 8.3 Mensajes de Certificado

| Situación | Mensaje |
|-----------|---------|
| **Activo** | "Tu certificado está listo para firmar facturas" |
| **Próximo a caducar** | "Tu certificado digital caduca en X días. Renuévalo para seguir firmando." |
| **Caducado** | "Certificado caducado. No puedes firmar facturas hasta que lo renueves." |
| **Cargando** | "Verificando certificado... Un momento." |
| **Error de carga** | "No se pudo cargar el certificado. Comprueba que el archivo y la contraseña son correctos." |

### 8.4 Mensajes de Seguridad (Confianza)

| Ubicación | Mensaje |
|-----------|---------|
| **Login** | "🔒 Tus datos nunca salen de tu ordenador" |
| **Certificado** | "🔒 Tu certificado nunca sale de este ordenador. Nosotros no tenemos acceso a él." |
| **Dashboard** | "🛡️ Tus facturas están protegidas con firma digital cualificada" |
| **Footer** | "Datos almacenados localmente · Cifrado de extremo a extremo · Cumple normativa AEAT" |

---

## 9. ANIMACIONES Y MICROINTERACCIONES

### 9.1 Principios

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  PRINCIPIOS DE ANIMACIÓN                                                │
│                                                                         │
│  1. PROPÓSITO: Toda animación debe tener un propósito (feedback,        │
│     guía visual, o confirmación). Nunca decorativa.                     │
│                                                                         │
│  2. DURACIÓN:                                                           │
│     • Microinteracciones: 150-200ms (hover, focus)                      │
│     • Transiciones de página: 300-400ms                                 │
│     • Animaciones de estado: 500-1000ms (firma, confirmación)           │
│                                                                         │
│  3. EASING:                                                             │
│     • Entrada: ease-out (rápido al inicio, suave al final)              │
│     • Salida: ease-in (suave al inicio, rápido al final)                │
│     • Movimiento: ease-in-out                                           │
│                                                                         │
│  4. REDUCIR MOVIMIENTO: Respetar preferencia del usuario                │
│     @media (prefers-reduced-motion: reduce) { ... }                     │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 9.2 Catálogo de Animaciones

| Elemento | Animación | Duración | Propósito |
|----------|-----------|----------|-----------|
| **Botón hover** | Scale 1.02 + shadow | 150ms | Feedback de interactividad |
| **Carga de datos** | Skeleton pulse | Loop | Indicar carga en progreso |
| **Toast entrada** | Slide-in desde derecha | 300ms | Llamar atención |
| **Toast salida** | Fade-out + slide-up | 200ms | Salida suave |
| **Modal entrada** | Fade + scale desde 0.95 | 200ms | Foco de atención |
| **Firma digital** | Secuencia 3 fases | 3000ms | Transmitir proceso legal |
| **Check de éxito** | Draw SVG path | 400ms | Confirmación satisfactoria |
| **Pulso de espera** | Scale + opacity loop | 2000ms | Indicar espera activa |
| **Confeti de éxito** | Particles explosion | 1500ms | Celebración (solo firma) |

---

## 10. RESPONSIVE Y ACCESIBILIDAD

### 10.1 Breakpoints

```css
/* Breakpoints del sistema */
--screen-sm:  640px;   /* Móvil grande */
--screen-md:  768px;   /* Tablet */
--screen-lg:  1024px;  /* Laptop */
--screen-xl:  1280px;  /* Desktop */
--screen-2xl: 1536px;  /* Desktop grande */

/* El sidebar colapsa en < 1024px */
/* El layout cambia a single-column en < 768px */
```

### 10.2 Accesibilidad (WCAG 2.1 AA)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  REQUISITOS DE ACCESIBILIDAD                                            │
│                                                                         │
│  ✓ Contraste mínimo 4.5:1 para texto normal                            │
│  ✓ Contraste mínimo 3:1 para texto grande y elementos UI               │
│  ✓ Focus visible en todos los elementos interactivos                   │
│  ✓ Navegación completa por teclado (Tab, Enter, Escape)                │
│  ✓ Labels en todos los inputs                                          │
│  ✓ ARIA labels donde sea necesario                                     │
│  ✓ Skip links para navegación                                          │
│  ✓ Textos alternativos en imágenes                                     │
│  ✓ No depender solo del color para transmitir información              │
│  ✓ Soporte para lectores de pantalla                                   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 11. ARQUITECTURA TÉCNICA DEL FRONTEND

### 11.1 Stack Recomendado

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  STACK FRONTEND RECOMENDADO                                             │
│                                                                         │
│  Framework:     React 18+ con TypeScript                                │
│  Build:         Vite (rápido, moderno)                                  │
│  Styling:       Tailwind CSS + CSS Modules para componentes custom      │
│  Estado:        Zustand (simple) o React Query (async)                  │
│  Routing:       React Router v6                                         │
│  Forms:         React Hook Form + Zod (validación)                      │
│  UI Library:    shadcn/ui (componentes accesibles, personalizables)     │
│  Animaciones:   Framer Motion                                           │
│  Icons:         Lucide React                                            │
│  Dates:         date-fns                                                │
│  Charts:        Recharts (si se necesitan gráficos)                     │
│                                                                         │
│  Desktop:       Electron (para app de escritorio con acceso local)      │
│  Mobile Auth:   React Native (para app authenticator)                   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 11.2 Estructura de Carpetas

```
frontend/
├── src/
│   ├── components/           # Componentes reutilizables
│   │   ├── ui/              # Primitivos (Button, Input, Card...)
│   │   ├── forms/           # Formularios (InvoiceForm, ClientForm...)
│   │   └── layout/          # Layout (Sidebar, TopBar, Modal...)
│   │
│   ├── pages/               # Páginas/Vistas
│   │   ├── auth/            # Login, Setup
│   │   ├── dashboard/       # Dashboard principal
│   │   ├── invoices/        # Listado, Crear, Ver factura
│   │   ├── clients/         # Gestión de clientes
│   │   └── settings/        # Configuración, Certificado
│   │
│   ├── hooks/               # Custom hooks
│   │   ├── useAuth.ts
│   │   ├── useCertificate.ts
│   │   └── useInvoice.ts
│   │
│   ├── services/            # Comunicación con backend local
│   │   ├── api.ts
│   │   ├── crypto.ts        # Firma, hash
│   │   └── storage.ts       # SQLite local
│   │
│   ├── stores/              # Estado global (Zustand)
│   │   ├── authStore.ts
│   │   └── invoiceStore.ts
│   │
│   ├── styles/              # Estilos globales
│   │   ├── globals.css
│   │   └── variables.css
│   │
│   └── utils/               # Utilidades
│       ├── formatters.ts    # Formato de números, fechas
│       └── validators.ts    # Validación de NIF, etc.
│
├── public/                  # Assets estáticos
└── electron/               # Código Electron (si es desktop)
```

---

## 12. RESUMEN EJECUTIVO

### Lo que transmite este diseño:

1. **CONFIANZA**: Paleta bancaria (azul navy + blanco), lenguaje claro, indicadores de seguridad omnipresentes.

2. **SIMPLICIDAD**: Regla de los 3 niveles, un botón héroe por pantalla, búsqueda global tipo Spotlight.

3. **SEGURIDAD PERCIBIDA**: Animación de firma como "ritual", sello digital visible, mensajes que refuerzan la privacidad local.

4. **PROFESIONALISMO**: Tipografía limpia, espaciado generoso, estados claramente diferenciados.

5. **ACCESIBILIDAD**: Diseñado para usuarios no técnicos, con feedback constante y guía paso a paso.

---

**Documento creado para: VERIDICO - Sistema de Facturación Homologado**
**Versión: 1.0**
**Fecha: Enero 2026**
