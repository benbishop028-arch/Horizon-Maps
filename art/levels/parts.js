    function buildSharedDefs(p) {
      return `
  <defs>
    <!-- Sombra suave general para elementos flotantes -->
    <filter id="${p}-shadow-soft" x="-20%" y="-20%" width="140%" height="140%">
      <feDropShadow dx="0" dy="4" stdDeviation="3.5" flood-color="#05241e" flood-opacity="0.38" />
    </filter>
    <filter id="${p}-shadow-car" x="-30%" y="-30%" width="160%" height="160%">
      <feDropShadow dx="0" dy="3" stdDeviation="2.2" flood-color="#04211c" flood-opacity="0.45" />
    </filter>
    <filter id="${p}-glow-mint" x="-15%" y="-15%" width="130%" height="130%">
      <feDropShadow dx="0" dy="0" stdDeviation="3" flood-color="#6efce6" flood-opacity="0.55" />
    </filter>

    <!-- Asfalto de paso elevado (3D soft) -->
    <linearGradient id="${p}-asphalt" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#87929e" />
      <stop offset="50%" stop-color="#6e7884" />
      <stop offset="100%" stop-color="#58616c" />
    </linearGradient>

    <!-- Asfalto de carretera inferior -->
    <linearGradient id="${p}-road-low" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#76818c" />
      <stop offset="100%" stop-color="#5a636e" />
    </linearGradient>

    <!-- Bordillo 3D claro -->
    <linearGradient id="${p}-curb" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#eef3f7" />
      <stop offset="100%" stop-color="#b5c0ca" />
    </linearGradient>

    <!-- Grosor inferior del puente (canto 3D) -->
    <linearGradient id="${p}-deck-side" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#58626d" />
      <stop offset="100%" stop-color="#39404a" />
    </linearGradient>

    <!-- Pilares cilíndricos de hormigón -->
    <linearGradient id="${p}-pillar" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#9ca7b3" />
      <stop offset="35%" stop-color="#d7e0e8" />
      <stop offset="75%" stop-color="#8d98a4" />
      <stop offset="100%" stop-color="#68727e" />
    </linearGradient>

    <!-- Ruta activa luminosa menta/cian -->
    <linearGradient id="${p}-mint" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#a8fff1" />
      <stop offset="50%" stop-color="#52ebd4" />
      <stop offset="100%" stop-color="#29ccb3" />
    </linearGradient>

    <!-- Copa de árbol 3D esponjosa -->
    <radialGradient id="${p}-tree-light" cx="35%" cy="30%" r="68%">
      <stop offset="0%" stop-color="#c3f5a4" />
      <stop offset="55%" stop-color="#74ca6d" />
      <stop offset="100%" stop-color="#3e8c47" />
    </radialGradient>
    <radialGradient id="${p}-tree-mid" cx="35%" cy="30%" r="70%">
      <stop offset="0%" stop-color="#a8e88c" />
      <stop offset="60%" stop-color="#5bb55a" />
      <stop offset="100%" stop-color="#31753b" />
    </radialGradient>

    <!-- Tronco y señal de madera -->
    <linearGradient id="${p}-wood" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#b88452" />
      <stop offset="40%" stop-color="#d9a673" />
      <stop offset="100%" stop-color="#855832" />
    </linearGradient>

    <!-- Parabrisas brillante de los coches -->
    <linearGradient id="${p}-glass" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#4d688a" />
      <stop offset="50%" stop-color="#233349" />
      <stop offset="100%" stop-color="#141e2e" />
    </linearGradient>

    <!-- Paletas pastel para coches 3D cute -->
    <radialGradient id="${p}-car-yellow" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#fff099" />
      <stop offset="50%" stop-color="#ffd24c" />
      <stop offset="100%" stop-color="#d99b1e" />
    </radialGradient>
    <radialGradient id="${p}-car-pink" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#ffd1e3" />
      <stop offset="50%" stop-color="#ff8fb8" />
      <stop offset="100%" stop-color="#d45786" />
    </radialGradient>
    <radialGradient id="${p}-car-blue" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#cceeff" />
      <stop offset="50%" stop-color="#78c2ff" />
      <stop offset="100%" stop-color="#3b88cc" />
    </radialGradient>
    <radialGradient id="${p}-car-coral" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#ffd6bd" />
      <stop offset="50%" stop-color="#ff9966" />
      <stop offset="100%" stop-color="#d46333" />
    </radialGradient>
    <radialGradient id="${p}-car-lavender" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#ecd9ff" />
      <stop offset="50%" stop-color="#c394ff" />
      <stop offset="100%" stop-color="#8957cc" />
    </radialGradient>
    <radialGradient id="${p}-car-mint" cx="35%" cy="25%" r="75%">
      <stop offset="0%" stop-color="#d4ffe8" />
      <stop offset="50%" stop-color="#7ce8b5" />
      <stop offset="100%" stop-color="#3da879" />
    </radialGradient>
  </defs>`;
    }

    /** Árbol 3D esponjoso */
    function drawTree(p, x, y, scale = 1) {
      return `
    <g transform="translate(${x}, ${y}) scale(${scale})">
      <ellipse cx="0" cy="14" rx="13" ry="5" fill="#062922" opacity="0.32" />
      <rect x="-3" y="0" width="6" height="14" rx="3" fill="url(#${p}-wood)" />
      <circle cx="-7" cy="-3" r="9" fill="url(#${p}-tree-mid)" />
      <circle cx="7" cy="-2" r="8.5" fill="url(#${p}-tree-mid)" />
      <circle cx="0" cy="-10" r="10.5" fill="url(#${p}-tree-light)" />
      <ellipse cx="-3" cy="-14" rx="4" ry="2.2" fill="#e6ffd6" opacity="0.55" transform="rotate(-20 -3 -14)" />
    </g>`;
    }

    /** Arbusto 3D esponjoso */
    function drawBush(p, x, y, scale = 1) {
      return `
    <g transform="translate(${x}, ${y}) scale(${scale})">
      <ellipse cx="0" cy="5" rx="12" ry="4" fill="#062922" opacity="0.3" />
      <circle cx="-6" cy="1" r="6.5" fill="url(#${p}-tree-mid)" />
      <circle cx="6" cy="2" r="5.8" fill="url(#${p}-tree-mid)" />
      <circle cx="0" cy="-2" r="7.5" fill="url(#${p}-tree-light)" />
      <ellipse cx="-2" cy="-5" rx="2.8" ry="1.5" fill="#e6ffd6" opacity="0.5" />
    </g>`;
    }

    /** Señal de madera cute */
    function drawSignpost(p, x, y, dir = 1, scale = 1) {
      const flip = dir < 0 ? 'scale(-1, 1)' : '';
      return `
    <g transform="translate(${x}, ${y}) scale(${scale}) ${flip}">
      <ellipse cx="0" cy="14" rx="7" ry="2.8" fill="#062922" opacity="0.3" />
      <rect x="-2" y="-6" width="4" height="20" rx="2" fill="url(#${p}-wood)" />
      <path d="M -9 -11 L 7 -11 L 12 -6.5 L 7 -2 L -9 -2 Z" fill="url(#${p}-wood)" stroke="#f0c896" stroke-width="0.8" stroke-linejoin="round" />
      <line x1="-5" y1="-6.5" x2="5" y2="-6.5" stroke="#fff3e0" stroke-width="1.2" stroke-linecap="round" opacity="0.7" />
    </g>`;
    }

    /** Pilar cilíndrico de hormigón */
    function drawPillar(p, x, yTop, height, width = 9) {
      const half = width / 2;
      return `
    <g>
      <ellipse cx="${x}" cy="${yTop + height}" rx="${half + 2.5}" ry="3" fill="#05241e" opacity="0.35" />
      <rect x="${x - half}" y="${yTop}" width="${width}" height="${height}" rx="2.5" fill="url(#${p}-pillar)" />
      <ellipse cx="${x}" cy="${yTop + height}" rx="${half}" ry="2" fill="#7d8894" />
    </g>`;
    }

    /** Coche 3D cute visto desde atrás/arriba (subiendo hacia el cruce) */
    function drawCarBack(p, x, y, colorKey, scale = 1, rotate = 0) {
      return `
    <g transform="translate(${x}, ${y}) rotate(${rotate}) scale(${scale})" filter="url(#${p}-shadow-car)">
      <!-- Ruedas -->
      <rect x="-15" y="-10" width="4" height="8" rx="2" fill="#222a33" />
      <rect x="11" y="-10" width="4" height="8" rx="2" fill="#222a33" />
      <rect x="-15" y="4" width="4" height="8" rx="2" fill="#222a33" />
      <rect x="11" y="4" width="4" height="8" rx="2" fill="#222a33" />
      <!-- Carrocería gordita -->
      <rect x="-13" y="-16" width="26" height="32" rx="9.5" fill="url(#${p}-car-${colorKey})" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1" />
      <!-- Parabrisas delantero y trasero -->
      <path d="M -9 -8 C -9 -12, 9 -12, 9 -8 L 8 -3 C 8 -1, -8 -1, -8 -3 Z" fill="url(#${p}-glass)" />
      <path d="M -8 5 C -8 3, 8 3, 8 5 L 9 10 C 9 12.5, -9 12.5, -9 10 Z" fill="url(#${p}-glass)" />
      <!-- Techo abombado -->
      <rect x="-8.5" y="-4" width="17" height="10" rx="4.5" fill="url(#${p}-car-${colorKey})" />
      <!-- Brillo glossy en techo y cristal -->
      <ellipse cx="-2.5" cy="-1.5" rx="4" ry="1.8" fill="#ffffff" opacity="0.5" />
      <path d="M -6 -8.5 Q 0 -10.5 6 -8.5" fill="none" stroke="#ffffff" stroke-width="1.3" stroke-linecap="round" opacity="0.55" />
      <!-- Faros traseros y delanteros -->
      <circle cx="-8.5" cy="13.5" r="2.1" fill="#ff5a6e" />
      <circle cx="8.5" cy="13.5" r="2.1" fill="#ff5a6e" />
      <circle cx="-8.5" cy="-14.5" r="2" fill="#fff9c4" />
      <circle cx="8.5" cy="-14.5" r="2" fill="#fff9c4" />
    </g>`;
    }

    /** Coche 3D cute visto de perfil inclinado (para rampas) */
    function drawCarSide(p, x, y, colorKey, scale = 1, rotate = 0, flipX = false) {
      const fx = flipX ? -1 : 1;
      return `
    <g transform="translate(${x}, ${y}) rotate(${rotate}) scale(${scale * fx}, ${scale})" filter="url(#${p}-shadow-car)">
      <!-- Sombra base -->
      <ellipse cx="0" cy="9" rx="17" ry="4" fill="#05241e" opacity="0.35" />
      <!-- Carrocería -->
      <path d="M -16 3 C -16 -3, -13 -6, -8 -7 L -5 -13 C -2 -15, 7 -15, 10 -12 L 13 -6 C 17 -5, 19 -2, 19 3 C 19 7, 16 8, 12 8 L -12 8 C -15 8, -16 6, -16 3 Z" fill="url(#${p}-car-${colorKey})" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1" />
      <!-- Ventanilla brillante -->
      <path d="M -6 -6 L -3.5 -11.5 C -1 -12.8, 5.5 -12.8, 8 -10.5 L 10.5 -6 Z" fill="url(#${p}-glass)" />
      <line x1="-2" y1="-10.5" x2="3.5" y2="-10.5" stroke="#ffffff" stroke-width="1.4" stroke-linecap="round" opacity="0.6" />
      <!-- Faro delantero y trasero -->
      <circle cx="17.5" cy="0" r="2.2" fill="#fff9c4" />
      <circle cx="-15" cy="0.5" r="1.8" fill="#ff5a6e" />
      <!-- Ruedas cute -->
      <circle cx="-9" cy="8" r="4.5" fill="#222a33" />
      <circle cx="-9" cy="8" r="2" fill="#cfd8e3" />
      <circle cx="10" cy="8" r="4.5" fill="#222a33" />
      <circle cx="10" cy="8" r="2" fill="#cfd8e3" />
    </g>`;
    }

    