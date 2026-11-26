// Enrutamiento centralizado con createBrowserRouter (react-router v8).
// El área de CLIENTE se anida bajo ClienteLayout; la de ADMIN bajo AdminLayout.
import { HomePage } from "@/client/page/home/HomePage"
import { ClienteLayout } from "@/client/page/layout/ClienteLayout"
import { createBrowserRouter, Navigate } from "react-router"

export const rootRouter = createBrowserRouter([
  {
    // ========== ÁREA DE CLIENTE ==========
    // Todo lo que cuelga de "/" comparte cabecera + pie de ClienteLayout.
    path: "/",
    element: <ClienteLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: "catalogo", lazy: async () => ({ Component: (await import("@/client/page/catalogo/CatalogoPage")).CatalogoPage }) },
      { path: "producto/:slug", lazy: async () => ({ Component: (await import("@/client/page/producto/ProductoPage")).ProductoPage }) },
      { path: "carrito", lazy: async () => ({ Component: (await import("@/client/page/carrito/CarritoPage")).CarritoPage }) },
      { path: "favoritos", lazy: async () => ({ Component: (await import("@/client/page/favoritos/FavoritosPage")).FavoritosPage }) },
      { path: "pedidos", lazy: async () => ({ Component: (await import("@/client/page/pedidos/PedidosPage")).PedidosPage }) },
      { path: "perfil", lazy: async () => ({ Component: (await import("@/client/page/usuarios/PerfilPage")).PerfilPage }) },
      { path: "contacto", lazy: async () => ({ Component: (await import("@/client/page/contacto/ContactoPage")).ContactoPage }) },
      // Compatibilidad con la ruta antigua del catálogo.
      { path: "productos", element: <Navigate to="/catalogo" replace /> },
    ],
  },
  {
    // ========== ÁREA DE ADMINISTRACIÓN ==========
    path: "/adm",
    lazy: async () => ({ Component: (await import("@/admin/layout/AdminLayout")).AdminLayout }),
    children: [{ index: true, lazy: async () => ({ Component: (await import("@/admin/AdminPage")).AdminPage }) }],
  },
  {
    // Cualquier ruta desconocida vuelve a la portada.
    path: "*",
    element: <Navigate to="/" replace />,
  },
])
