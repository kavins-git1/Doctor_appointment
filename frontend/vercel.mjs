

export const config = {
  framework: "vite",
  buildCommand: "npm run build",
  outputDirectory: "dist",
 rewrites: [
  {
    source: "/api/:path*",
    destination: "https://doctor-appointment-b7ts.onrender.com/api/:path*"
  },
  {
    source: "/(.*)",
    destination: "/index.html"
  }
],
  headers: [
    {
      source: "/(.*)",
      headers: [
        { key: "X-Content-Type-Options", value: "nosniff" },
        { key: "X-Frame-Options", value: "DENY" },
        { key: "Referrer-Policy", value: "no-referrer" },
        {
          key: "Content-Security-Policy",
          value:
            "default-src 'self'; script-src 'self' https://checkout.razorpay.com; frame-src 'self' https://*.razorpay.com; connect-src 'self' https://*.razorpay.com; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https://*.razorpay.com; object-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'"
        }
      ]
    }
  ]
};
