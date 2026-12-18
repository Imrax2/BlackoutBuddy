import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // the idle dev badge sits over the rail's bottom buttons; errors still show
  devIndicators: false,
  cacheComponents: true,
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
