const SCENARIOS = [
      // 1. Giro derecha bajo paso elevado
      {
        id: 's1',
        file: '01-giro-derecha-bajo-paso.svg',
        label: '1 · Giro de 90° bajo un paso elevado',
        distance: '200',
        street: 'Western Express Highway',
        turnIcon: 'right',
        instructionHtml: 'Gire a la derecha y <span class="font-bold text-[#7dfce6]">PASE POR DEBAJO</span> del paso elevado',
        voice: 'Voz: «En 200 metros, gire a la derecha y pase por debajo del paso elevado».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Carretera inferior (base gris + rama izquierda) -->
  <g>
    <!-- Rama izquierda gris -->
    <polygon points="18,128 170,126 172,148 18,150" fill="url(#${p}-road-low)" />
    <line x1="18" y1="128" x2="170" y2="126" stroke="#d4dce3" stroke-width="2.5" stroke-linecap="round" />
    <line x1="18" y1="150" x2="170" y2="148" stroke="#b5c0ca" stroke-width="2.5" stroke-linecap="round" />
    <line x1="28" y1="139" x2="152" y2="137" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.65" />

    <!-- Rama derecha y acceso inferior (base para la ruta activa) -->
    <polygon points="150,210 170,126 372,126 382,150 226,150 236,210" fill="#5e6975" />
    <path d="M 148 210 L 169 126 L 372 126" fill="none" stroke="#dce4ec" stroke-width="3" stroke-linejoin="round" />
    <path d="M 237 210 L 226 150 L 382 150" fill="none" stroke="#b7c3ce" stroke-width="3" stroke-linejoin="round" />
  </g>

  <!-- 2. Ruta activa luminosa menta (giro 90° a la derecha) -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 192 206 L 195 148 C 196 139, 202 137, 212 137 L 352 137" fill="none" stroke="url(#${p}-mint)" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 192 206 L 195 148 C 196 139, 202 137, 212 137 L 352 137" fill="none" stroke="#ffffff" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <!-- Punta de flecha 3D gordita -->
    <path d="M 344 123 L 373 137 L 344 151 C 348 143, 348 131, 344 123 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 3. Sombra proyectada del paso elevado sobre la carretera y la ruta -->
  <polygon points="196,42 222,42 365,186 328,186" fill="#04211b" opacity="0.34" />

  <!-- 4. Pilares del paso elevado -->
  ${drawPillar(p, 212, 62, 34, 8)}
  ${drawPillar(p, 246, 95, 36, 8.5)}
  ${drawPillar(p, 308, 152, 36, 9)}
  ${drawPillar(p, 344, 168, 22, 9)}

  <!-- 5. Paso elevado diagonal (canto 3D + tablero + bordillos + líneas) -->
  <g filter="url(#${p}-shadow-soft)">
    <!-- Grosor inferior 3D -->
    <polygon points="184,38 334,174 334,185 184,47" fill="url(#${p}-deck-side)" />
    <polygon points="334,174 366,166 366,177 334,185" fill="#2c323b" />
    <!-- Tablero de asfalto -->
    <polygon points="184,38 214,32 366,166 334,174" fill="url(#${p}-asphalt)" />
    <!-- Bordillos 3D claros -->
    <path d="M 184 38 L 334 174" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <path d="M 214 32 L 366 166" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <!-- Línea discontinua central -->
    <line x1="201" y1="37" x2="348" y2="168" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="8 6" stroke-linecap="round" opacity="0.88" />
  </g>

  <!-- 6. Vegetación cute, señal de madera y coche amarillo -->
  ${drawTree(p, 118, 86, 1.15)}
  ${drawBush(p, 148, 102, 0.9)}
  ${drawTree(p, 326, 84, 0.95)}
  ${drawBush(p, 260, 174, 1.0)}
  ${drawSignpost(p, 112, 164, 1, 1.1)}
  ${drawCarBack(p, 193, 178, 'yellow', 0.98, 0)}
</svg>`
      },

      // 2. Dos pasos elevados que se cruzan
      {
        id: 's2',
        file: '02-giro-derecha-dos-pasos.svg',
        label: '2 · Dos pasos elevados que se cruzan (tu caso de la NH48)',
        distance: '200',
        street: 'Nehru Road',
        turnIcon: 'right',
        instructionHtml: 'Gire a la derecha y <span class="font-bold text-[#7dfce6]">PASE POR DEBAJO</span> de los pasos elevados',
        voice: 'Voz: «... gire a la derecha y pase por debajo de los pasos elevados».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Carretera inferior -->
  <g>
    <polygon points="18,132 168,130 170,152 18,154" fill="url(#${p}-road-low)" />
    <line x1="18" y1="132" x2="168" y2="130" stroke="#d4dce3" stroke-width="2.5" stroke-linecap="round" />
    <line x1="18" y1="154" x2="168" y2="152" stroke="#b5c0ca" stroke-width="2.5" stroke-linecap="round" />
    <line x1="28" y1="143" x2="150" y2="141" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.65" />

    <polygon points="148,210 168,130 370,130 380,154 224,154 234,210" fill="#5e6975" />
    <path d="M 148 210 L 168 130 L 370 130" fill="none" stroke="#dce4ec" stroke-width="3" stroke-linejoin="round" />
    <path d="M 234 210 L 224 154 L 380 154" fill="none" stroke="#b7c3ce" stroke-width="3" stroke-linejoin="round" />
  </g>

  <!-- 2. Ruta activa luminosa menta -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 190 206 L 193 152 C 194 143, 200 141, 210 141 L 350 141" fill="none" stroke="url(#${p}-mint)" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 190 206 L 193 152 C 194 143, 200 141, 210 141 L 350 141" fill="none" stroke="#ffffff" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <path d="M 342 127 L 371 141 L 342 155 C 346 147, 346 135, 342 127 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 3. Sombras de ambos pasos elevados -->
  <rect x="20" y="95" width="360" height="16" rx="4" fill="#04211b" opacity="0.28" />
  <polygon points="212,42 238,42 368,186 332,186" fill="#04211b" opacity="0.34" />

  <!-- 4. Pilares del paso elevado horizontal (fondo) -->
  ${drawPillar(p, 58, 72, 34, 8)}
  ${drawPillar(p, 152, 72, 34, 8)}
  ${drawPillar(p, 250, 72, 34, 8)}
  ${drawPillar(p, 344, 72, 34, 8)}

  <!-- 5. Paso elevado horizontal (nivel medio) -->
  <g filter="url(#${p}-shadow-soft)">
    <rect x="18" y="68" width="364" height="10" rx="2" fill="url(#${p}-deck-side)" />
    <rect x="18" y="54" width="364" height="16" rx="3" fill="url(#${p}-asphalt)" />
    <line x1="18" y1="54" x2="382" y2="54" stroke="url(#${p}-curb)" stroke-width="3.5" stroke-linecap="round" />
    <line x1="18" y1="70" x2="382" y2="70" stroke="url(#${p}-curb)" stroke-width="3.5" stroke-linecap="round" />
    <line x1="28" y1="62" x2="372" y2="62" stroke="#ffffff" stroke-width="2" stroke-dasharray="10 7" opacity="0.85" />
  </g>

  <!-- 6. Pilares del paso elevado diagonal (primer plano) -->
  ${drawPillar(p, 298, 146, 38, 8.5)}
  ${drawPillar(p, 342, 166, 22, 9)}

  <!-- 7. Paso elevado diagonal (nivel superior) -->
  <g filter="url(#${p}-shadow-soft)">
    <polygon points="200,34 334,174 334,185 200,44" fill="url(#${p}-deck-side)" />
    <polygon points="334,174 366,166 366,177 334,185" fill="#2c323b" />
    <polygon points="200,34 230,28 366,166 334,174" fill="url(#${p}-asphalt)" />
    <path d="M 200 34 L 334 174" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <path d="M 230 28 L 366 166" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="216" y1="33" x2="348" y2="168" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="8 6" stroke-linecap="round" opacity="0.9" />
  </g>

  <!-- 8. Vegetación cute y coche rosa pastel -->
  ${drawTree(p, 114, 128, 1.15)}
  ${drawBush(p, 96, 174, 1.05)}
  ${drawBush(p, 250, 176, 0.85)}
  ${drawCarBack(p, 191, 179, 'pink', 0.98, 0)}
</svg>`
      },

      // 3. Giro izquierda bajo paso elevado (espejo del #1)
      {
        id: 's3',
        file: '03-giro-izquierda-bajo-paso.svg',
        label: '3 · Lo mismo hacia la izquierda',
        distance: '350',
        street: 'S.V. Road',
        turnIcon: 'left',
        instructionHtml: 'Gire a la izquierda y <span class="font-bold text-[#7dfce6]">PASE POR DEBAJO</span> del paso elevado',
        voice: 'Voz: «En 350 metros, gire a la izquierda y pase por debajo del paso elevado».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Carretera inferior -->
  <g>
    <!-- Rama derecha gris -->
    <polygon points="230,126 382,128 382,150 228,148" fill="url(#${p}-road-low)" />
    <line x1="230" y1="126" x2="382" y2="128" stroke="#d4dce3" stroke-width="2.5" stroke-linecap="round" />
    <line x1="230" y1="148" x2="382" y2="150" stroke="#b5c0ca" stroke-width="2.5" stroke-linecap="round" />
    <line x1="248" y1="137" x2="372" y2="139" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.65" />

    <!-- Rama izquierda y acceso inferior -->
    <polygon points="250,210 230,126 28,126 18,150 174,150 164,210" fill="#5e6975" />
    <path d="M 252 210 L 231 126 L 28 126" fill="none" stroke="#dce4ec" stroke-width="3" stroke-linejoin="round" />
    <path d="M 163 210 L 174 150 L 18 150" fill="none" stroke="#b7c3ce" stroke-width="3" stroke-linejoin="round" />
  </g>

  <!-- 2. Ruta activa luminosa menta (giro 90° a la izquierda) -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 208 206 L 205 148 C 204 139, 198 137, 188 137 L 48 137" fill="none" stroke="url(#${p}-mint)" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 208 206 L 205 148 C 204 139, 198 137, 188 137 L 48 137" fill="none" stroke="#ffffff" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <path d="M 56 123 L 27 137 L 56 151 C 52 143, 52 131, 56 123 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 3. Sombra proyectada del paso elevado -->
  <polygon points="204,42 178,42 35,186 72,186" fill="#04211b" opacity="0.34" />

  <!-- 4. Pilares del paso elevado -->
  ${drawPillar(p, 188, 62, 34, 8)}
  ${drawPillar(p, 154, 95, 36, 8.5)}
  ${drawPillar(p, 92, 152, 36, 9)}
  ${drawPillar(p, 56, 168, 22, 9)}

  <!-- 5. Paso elevado diagonal (de centro-arriba a abajo-izquierda) -->
  <g filter="url(#${p}-shadow-soft)">
    <polygon points="216,38 66,174 66,185 216,47" fill="url(#${p}-deck-side)" />
    <polygon points="66,174 34,166 34,177 66,185" fill="#2c323b" />
    <polygon points="216,38 186,32 34,166 66,174" fill="url(#${p}-asphalt)" />
    <path d="M 216 38 L 66 174" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <path d="M 186 32 L 34 166" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="199" y1="37" x2="52" y2="168" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="8 6" stroke-linecap="round" opacity="0.88" />
  </g>

  <!-- 6. Vegetación cute y coche azul cielo -->
  ${drawTree(p, 286, 86, 1.1)}
  ${drawBush(p, 252, 102, 0.9)}
  ${drawTree(p, 74, 84, 0.95)}
  ${drawTree(p, 306, 152, 1.05)}
  ${drawBush(p, 140, 174, 0.95)}
  ${drawCarBack(p, 207, 178, 'blue', 0.98, 0)}
</svg>`
      },

      // 4. Siga por el paso elevado (sube hacia la derecha)
      {
        id: 's4',
        file: '04-siga-paso-elevado-der.svg',
        label: '4 · Tu carretera sube; la de abajo sigue a tu lado y se separa',
        distance: '400',
        street: 'Western Express Highway',
        turnIcon: 'up',
        instructionHtml: '<span class="font-bold text-[#7dfce6]">SIGA</span> por el paso elevado',
        voice: 'Voz: «En 400 metros, siga por el paso elevado».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Carretera inferior que se separa por abajo -->
  <g>
    <path d="M 28 198 L 195 142 C 215 136, 232 136, 255 140 L 372 158" fill="none" stroke="url(#${p}-road-low)" stroke-width="26" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 28 185 L 195 129 C 215 123, 232 123, 255 127 L 372 145" fill="none" stroke="#d4dce3" stroke-width="2.5" stroke-linecap="round" />
    <path d="M 28 211 L 195 155 C 215 149, 232 149, 255 153 L 372 171" fill="none" stroke="#b5c0ca" stroke-width="2.5" stroke-linecap="round" />
    <path d="M 38 198 L 195 142 C 215 136, 232 136, 255 140 L 364 157" fill="none" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.7" />
  </g>

  <!-- 2. Sombra del paso elevado proyectada en el suelo -->
  <polygon points="105,172 346,96 368,112 135,186" fill="#04211b" opacity="0.32" />

  <!-- 3. Pilares del paso elevado -->
  ${drawPillar(p, 152, 128, 36, 8)}
  ${drawPillar(p, 214, 96, 48, 9)}
  ${drawPillar(p, 278, 76, 48, 9)}
  ${drawPillar(p, 336, 58, 48, 9)}

  <!-- 4. Paso elevado subiendo de abajo-izquierda a arriba-derecha -->
  <g filter="url(#${p}-shadow-soft)">
    <!-- Grosor inferior 3D -->
    <path d="M 24 186 L 106 160 L 204 94 L 356 46 L 356 58 L 204 106 L 106 172 L 24 196 Z" fill="url(#${p}-deck-side)" />
    <!-- Tablero superior -->
    <path d="M 16 172 L 96 146 L 194 80 L 344 32 L 364 46 L 204 96 L 106 162 L 26 188 Z" fill="url(#${p}-asphalt)" />
    <!-- Bordillos 3D claros -->
    <path d="M 16 172 L 96 146 L 194 80 L 344 32" fill="none" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 26 188 L 106 162 L 204 96 L 364 46" fill="none" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" />
  </g>

  <!-- 5. Ruta activa luminosa menta SUBIENDO por el paso elevado -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 26 179 L 101 154 L 199 88 L 334 45" fill="none" stroke="url(#${p}-mint)" stroke-width="14" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 26 179 L 101 154 L 199 88 L 334 45" fill="none" stroke="#ffffff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" opacity="0.5" />
    <!-- Punta de flecha apuntando arriba-derecha -->
    <path d="M 322 36 L 355 38 L 332 58 C 334 50, 330 41, 322 36 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 6. Vegetación cute, señal y coche amarillo subiendo la rampa -->
  ${drawTree(p, 110, 108, 1.15)}
  ${drawBush(p, 84, 124, 0.85)}
  ${drawSignpost(p, 336, 126, 1, 1.05)}
  ${drawCarSide(p, 154, 114, 'yellow', 1.0, -32, false)}
</svg>`
      },

      // 5. Siga por el paso elevado (espejo: sube hacia la izquierda)
      {
        id: 's5',
        file: '05-siga-paso-elevado-izq.svg',
        label: '5 · Lo mismo, visto desde el otro lado',
        distance: '400',
        street: 'Western Express Highway',
        turnIcon: 'up',
        instructionHtml: '<span class="font-bold text-[#7dfce6]">SIGA</span> por el paso elevado',
        voice: 'Voz: «En 400 metros, siga por el paso elevado».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Carretera inferior que se separa por abajo -->
  <g>
    <path d="M 372 198 L 205 142 C 185 136, 168 136, 145 140 L 28 158" fill="none" stroke="url(#${p}-road-low)" stroke-width="26" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 372 185 L 205 129 C 185 123, 168 123, 145 127 L 28 145" fill="none" stroke="#d4dce3" stroke-width="2.5" stroke-linecap="round" />
    <path d="M 372 211 L 205 155 C 185 149, 168 149, 145 153 L 28 171" fill="none" stroke="#b5c0ca" stroke-width="2.5" stroke-linecap="round" />
    <path d="M 362 198 L 205 142 C 185 136, 168 136, 145 140 L 36 157" fill="none" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.7" />
  </g>

  <!-- 2. Sombra del paso elevado -->
  <polygon points="295,172 54,96 32,112 265,186" fill="#04211b" opacity="0.32" />

  <!-- 3. Pilares del paso elevado -->
  ${drawPillar(p, 248, 128, 36, 8)}
  ${drawPillar(p, 186, 96, 48, 9)}
  ${drawPillar(p, 122, 76, 48, 9)}
  ${drawPillar(p, 64, 58, 48, 9)}

  <!-- 4. Paso elevado subiendo de abajo-derecha a arriba-izquierda -->
  <g filter="url(#${p}-shadow-soft)">
    <path d="M 376 186 L 294 160 L 196 94 L 44 46 L 44 58 L 196 106 L 294 172 L 376 196 Z" fill="url(#${p}-deck-side)" />
    <path d="M 384 172 L 304 146 L 206 80 L 56 32 L 36 46 L 196 96 L 294 162 L 374 188 Z" fill="url(#${p}-asphalt)" />
    <path d="M 384 172 L 304 146 L 206 80 L 56 32" fill="none" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 374 188 L 294 162 L 196 96 L 36 46" fill="none" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" />
  </g>

  <!-- 5. Ruta activa luminosa menta SUBIENDO hacia la izquierda -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 374 179 L 299 154 L 201 88 L 66 45" fill="none" stroke="url(#${p}-mint)" stroke-width="14" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 374 179 L 299 154 L 201 88 L 66 45" fill="none" stroke="#ffffff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" opacity="0.5" />
    <path d="M 78 36 L 45 38 L 68 58 C 66 50, 70 41, 78 36 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 6. Vegetación cute y coche naranja coral subiendo -->
  ${drawTree(p, 294, 108, 1.15)}
  ${drawBush(p, 322, 126, 0.9)}
  ${drawBush(p, 74, 134, 0.85)}
  ${drawCarSide(p, 246, 114, 'coral', 1.0, 32, true)}
</svg>`
      },

      // 6. Cruzas por debajo y giras a la derecha por su lateral
      {
        id: 's6',
        file: '06-cruce-bajo-paso-der.svg',
        label: '6 · Cruzas por debajo y giras a la derecha por su lateral',
        distance: '250',
        street: 'WEH Service Road',
        turnIcon: 'right',
        instructionHtml: '<span class="font-bold text-[#7dfce6]">PASE POR DEBAJO</span> del paso elevado y luego gire a la derecha',
        voice: 'Voz: «En 250 metros, pase por debajo del paso elevado y luego gire a la derecha».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Vía de servicio trasera (detrás del paso elevado) y carretera vertical -->
  <g>
    <!-- Vía de servicio horizontal superior -->
    <rect x="18" y="64" width="364" height="24" fill="url(#${p}-road-low)" />
    <line x1="18" y1="64" x2="382" y2="64" stroke="#d4dce3" stroke-width="2.5" />
    <line x1="18" y1="88" x2="382" y2="88" stroke="#b5c0ca" stroke-width="2.5" />

    <!-- Vía de servicio inferior tenue -->
    <rect x="18" y="164" width="364" height="18" fill="url(#${p}-road-low)" opacity="0.65" />

    <!-- Carretera vertical que cruza por debajo -->
    <polygon points="154,212 174,64 226,64 246,212" fill="#5e6975" />
    <line x1="154" y1="212" x2="174" y2="64" stroke="#dce4ec" stroke-width="3" />
    <line x1="246" y1="212" x2="226" y2="64" stroke="#b7c3ce" stroke-width="3" />
  </g>

  <!-- 2. Ruta activa luminosa menta (pasa POR DEBAJO del puente y gira a la derecha detrás) -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 200 208 L 200 84 C 200 77, 205 76, 214 76 L 348 76" fill="none" stroke="url(#${p}-mint)" stroke-width="16" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 200 208 L 200 84 C 200 77, 205 76, 214 76 L 348 76" fill="none" stroke="#ffffff" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <path d="M 340 63 L 369 76 L 340 89 C 344 82, 344 70, 340 63 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 3. Sombra proyectada del paso elevado horizontal sobre la carretera vertical -->
  <rect x="18" y="128" width="364" height="22" fill="#04211b" opacity="0.34" />

  <!-- 4. Pilares del paso elevado horizontal -->
  ${drawPillar(p, 56, 114, 34, 9)}
  ${drawPillar(p, 134, 114, 34, 9)}
  ${drawPillar(p, 266, 114, 34, 9)}
  ${drawPillar(p, 344, 114, 34, 9)}

  <!-- 5. Paso elevado horizontal (por encima de la ruta menta) -->
  <g filter="url(#${p}-shadow-soft)">
    <rect x="16" y="112" width="368" height="12" rx="2" fill="url(#${p}-deck-side)" />
    <rect x="16" y="90" width="368" height="24" rx="3" fill="url(#${p}-asphalt)" />
    <line x1="16" y1="90" x2="384" y2="90" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="16" y1="114" x2="384" y2="114" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="28" y1="102" x2="372" y2="102" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="10 7" opacity="0.88" />
  </g>

  <!-- 6. Vegetación cute y coche lavanda pastel -->
  ${drawTree(p, 118, 44, 0.8)}
  ${drawTree(p, 286, 44, 0.85)}
  ${drawTree(p, 116, 174, 1.0)}
  ${drawBush(p, 286, 176, 0.9)}
  ${drawCarBack(p, 200, 184, 'lavender', 0.95, 0)}
</svg>`
      },

      // 7. Cruzas por debajo y giras a la izquierda (espejo del #6)
      {
        id: 's7',
        file: '07-cruce-bajo-paso-izq.svg',
        label: '7 · Lo mismo, girando a la izquierda',
        distance: '250',
        street: 'WEH Service Road',
        turnIcon: 'left',
        instructionHtml: '<span class="font-bold text-[#7dfce6]">PASE POR DEBAJO</span> del paso elevado y luego gire a la izquierda',
        voice: 'Voz: «... pase por debajo del paso elevado y luego gire a la izquierda».',
        buildSvg: (p) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}

  <!-- 1. Vía de servicio trasera y carretera vertical -->
  <g>
    <rect x="18" y="64" width="364" height="24" fill="url(#${p}-road-low)" />
    <line x1="18" y1="64" x2="382" y2="64" stroke="#d4dce3" stroke-width="2.5" />
    <line x1="18" y1="88" x2="382" y2="88" stroke="#b5c0ca" stroke-width="2.5" />

    <rect x="18" y="164" width="364" height="18" fill="url(#${p}-road-low)" opacity="0.65" />

    <polygon points="154,212 174,64 226,64 246,212" fill="#5e6975" />
    <line x1="154" y1="212" x2="174" y2="64" stroke="#dce4ec" stroke-width="3" />
    <line x1="246" y1="212" x2="226" y2="64" stroke="#b7c3ce" stroke-width="3" />
  </g>

  <!-- 2. Ruta activa luminosa menta (pasa POR DEBAJO y gira a la izquierda detrás) -->
  <g filter="url(#${p}-glow-mint)">
    <path d="M 200 208 L 200 84 C 200 77, 195 76, 186 76 L 52 76" fill="none" stroke="url(#${p}-mint)" stroke-width="16" stroke-linecap="round" stroke-linejoin="round" />
    <path d="M 200 208 L 200 84 C 200 77, 195 76, 186 76 L 52 76" fill="none" stroke="#ffffff" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <path d="M 60 63 L 31 76 L 60 89 C 56 82, 56 70, 60 63 Z" fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>

  <!-- 3. Sombra proyectada del paso elevado -->
  <rect x="18" y="128" width="364" height="22" fill="#04211b" opacity="0.34" />

  <!-- 4. Pilares del paso elevado -->
  ${drawPillar(p, 56, 114, 34, 9)}
  ${drawPillar(p, 134, 114, 34, 9)}
  ${drawPillar(p, 266, 114, 34, 9)}
  ${drawPillar(p, 344, 114, 34, 9)}

  <!-- 5. Paso elevado horizontal -->
  <g filter="url(#${p}-shadow-soft)">
    <rect x="16" y="112" width="368" height="12" rx="2" fill="url(#${p}-deck-side)" />
    <rect x="16" y="90" width="368" height="24" rx="3" fill="url(#${p}-asphalt)" />
    <line x1="16" y1="90" x2="384" y2="90" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="16" y1="114" x2="384" y2="114" stroke="url(#${p}-curb)" stroke-width="4.5" stroke-linecap="round" />
    <line x1="28" y1="102" x2="372" y2="102" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="10 7" opacity="0.88" />
  </g>

  <!-- 6. Vegetación cute y coche verde menta pastel -->
  ${drawTree(p, 114, 44, 0.85)}
  ${drawTree(p, 282, 44, 0.8)}
  ${drawTree(p, 284, 174, 1.0)}
  ${drawBush(p, 114, 176, 0.9)}
  ${drawCarBack(p, 200, 184, 'mint', 0.95, 0)}
</svg>`
      }
    ];

    /** Iconos de flecha de giro para la cabecera de la tarjeta GPS */
    