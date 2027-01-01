export interface LegalSeccion {
  titulo: string
  parrafos?: string[]
  lista?: string[]
}

export interface LegalPage {
  slug: string
  titulo: string
  actualizado: string
  intro: string
  secciones: LegalSeccion[]
}

const CONTACTO = '[correo de contacto]'
const TELEFONO = '[teléfono]'
const DIRECCION = '[dirección]'
const NIT = '[NIT]'

export const LEGAL_PAGES: LegalPage[] = [
  {
    slug: 'terminos-y-condiciones',
    titulo: 'Términos y Condiciones',
    actualizado: 'diciembre de 2026',
    intro:
      'Estos términos y condiciones regulan el uso del sitio web y la compra de productos de Flores Eternas LP. Al realizar un pedido, aceptas las condiciones aquí descritas.',
    secciones: [
      {
        titulo: '1. Identificación',
        parrafos: [
          `El sitio es operado por Flores Eternas LP, con NIT ${NIT}, domicilio en ${DIRECCION}, Palmira, Valle del Cauca, Colombia. Canales de contacto: ${CONTACTO} y ${TELEFONO}.`,
        ],
      },
      {
        titulo: '2. Productos',
        parrafos: [
          'Los productos son ramos de flores eternas elaborados de forma artesanal. Las fotografías son de referencia y pueden presentar variaciones mínimas de color, forma o disponibilidad de insumos.',
          'Los precios se expresan en pesos colombianos (COP) e incluyen los impuestos aplicables cuando corresponda.',
        ],
      },
      {
        titulo: '3. Pedidos y pagos',
        parrafos: [
          'El pedido queda confirmado una vez recibido el pago o el abono inicial aprobado por la pasarela de pagos. Para pedidos personalizados se requiere abono del 50% y el saldo restante puede pagarse antes de la entrega.',
          'La disponibilidad de los productos está sujeta a stock y a validación al momento de la compra.',
        ],
      },
      {
        titulo: '4. Entregas',
        parrafos: [
          'Los pedidos de entrega inmediata se despachan según disponibilidad. Los ramos personalizados requieren un mínimo de cinco (5) días hábiles de anticipación.',
          'El cliente debe suministrar datos correctos y completos de entrega. En caso de retiro en local, el cliente debe presentarse en la dirección indicada.',
        ],
      },
      {
        titulo: '5. Uso del sitio',
        parrafos: [
          'El usuario se compromete a usar el sitio de forma lícita y a no realizar acciones que afecten su funcionamiento o seguridad.',
        ],
      },
      {
        titulo: '6. Tratamiento de datos personales',
        parrafos: [
          'Al realizar un pedido, el cliente autoriza de manera previa, expresa e informada a Flores Eternas LP para recolectar, almacenar, usar, circular y suprimir sus datos personales (nombre, correo electrónico, teléfono, cédula y dirección de entrega) con las finalidades de procesar el pedido, coordinarlo y entregarlo, atender novedades, cumplir obligaciones legales, contables y tributarias, y contactarle sobre su compra.',
          `Esta autorización se otorga conforme a la Ley 1581 de 2012, el Decreto 1377 de 2013 y demás normas concordantes. El titular puede conocer, actualizar, rectificar y suprimir su información o revocar la autorización escribiendo a ${CONTACTO}.`,
          'El detalle completo del tratamiento, finalidades, derechos del titular y medidas de seguridad se encuentra en la Política de Privacidad y Tratamiento de Datos Personales publicada en este sitio.',
        ],
      },
      {
        titulo: '7. Modificaciones',
        parrafos: [
          'Flores Eternas LP puede actualizar estos términos en cualquier momento. La versión vigente estará publicada en esta página.',
        ],
      },
    ],
  },
  {
    slug: 'politica-de-privacidad',
    titulo: 'Política de Privacidad y Tratamiento de Datos Personales',
    actualizado: 'diciembre de 2026',
    intro:
      'En cumplimiento de la Ley 1581 de 2012 y sus decretos reglamentarios, informamos cómo recolectamos, usamos y protegemos tus datos personales.',
    secciones: [
      {
        titulo: '1. Responsable del tratamiento',
        parrafos: [
          `Flores Eternas LP, NIT ${NIT}, con domicilio en ${DIRECCION}, Palmira, Valle del Cauca. Correo de contacto para datos personales: ${CONTACTO}.`,
        ],
      },
      {
        titulo: '2. Datos que recolectamos',
        lista: [
          'Datos de identificación y contacto: nombre, correo electrónico, teléfono, cédula y dirección de entrega.',
          'Datos del pedido: productos seleccionados, fechas de entrega, valores y estado de pago.',
          'Datos técnicos básicos de navegación necesarios para el funcionamiento del sitio.',
        ],
      },
      {
        titulo: '3. Finalidades',
        lista: [
          'Procesar, confirmar y entregar los pedidos realizados.',
          'Contactarte para coordinar la entrega o atender novedades del pedido.',
          'Cumplir obligaciones legales, contables y tributarias.',
          'Enviar comunicaciones relacionadas con tu pedido o, si lo autorizas, información comercial.',
        ],
      },
      {
        titulo: '4. Derechos del titular',
        parrafos: [
          `Puedes conocer, actualizar, rectificar y solicitar la supresión de tus datos, así como revocar la autorización, escribiendo a ${CONTACTO}. Responderemos dentro de los plazos legales.`,
        ],
      },
      {
        titulo: '5. Autorización y consentimiento',
        parrafos: [
          'Al finalizar una compra, el cliente marca de forma obligatoria la casilla de autorización de tratamiento de datos personales. Flores Eternas LP registra la fecha y hora de dicha autorización junto con el pedido, así como la versión de esta política vigente al momento de la aceptación.',
          'La autorización puede ser revocada en cualquier momento mediante comunicación escrita al correo de contacto, sin efecto retroactivo sobre tratamientos ya realizados.',
        ],
      },
      {
        titulo: '6. Seguridad y conservación',
        parrafos: [
          'Adoptamos medidas razonables de seguridad para proteger tu información y la conservamos durante el tiempo necesario para las finalidades descritas y las obligaciones legales.',
        ],
      },
      {
        titulo: '7. Transferencias y encargados',
        parrafos: [
          'La información se almacena en servidores de terceros que actúan como encargados del tratamiento y la pasarela de pagos Wompi procesa los datos necesarios para la transacción. Con ellos se suscriben o exigen medidas contractuales y técnicas de protección equivalentes.',
        ],
      },
    ],
  },
  {
    slug: 'politica-de-reembolsos',
    titulo: 'Política de Devoluciones y Reembolsos',
    actualizado: 'diciembre de 2026',
    intro:
      'Esta política se rige por la Ley 1480 de 2011 (Estatuto del Consumidor) y aplica a las compras realizadas en Flores Eternas LP.',
    secciones: [
      {
        titulo: '1. Productos personalizados',
        parrafos: [
          'Los ramos personalizados se elaboran bajo especificaciones del cliente. Por tratarse de productos confeccionados a medida, no aplica el derecho de retracto, salvo que el producto presente defectos de calidad o no corresponda a lo solicitado.',
        ],
      },
      {
        titulo: '2. Productos de entrega inmediata',
        parrafos: [
          'El cliente puede ejercer el derecho de retracto dentro de los cinco (5) días hábiles siguientes a la entrega, siempre que el producto se encuentre en las mismas condiciones en que fue recibido. Los costos de transporte asociados podrán ser descontados del reembolso.',
        ],
      },
      {
        titulo: '3. Solicitudes por calidad o errores',
        parrafos: [
          `Si el producto llega en mal estado o no coincide con lo pedido, contáctanos a ${CONTACTO} o ${TELEFONO} dentro de las veinticuatro (24) horas siguientes a la entrega, adjuntando evidencia fotográfica. Evaluaremos el caso y podremos reponer el producto o realizar el reembolso correspondiente.`,
        ],
      },
      {
        titulo: '4. Reembolsos',
        parrafos: [
          'Cuando proceda un reembolso, se realizará por el mismo medio de pago utilizado, dentro de los plazos operativos de la entidad financiera o pasarela de pagos, una vez aprobada la solicitud.',
        ],
      },
    ],
  },
  {
    slug: 'politica-de-cookies',
    titulo: 'Política de Cookies',
    actualizado: 'diciembre de 2026',
    intro:
      'Esta política explica cómo Flores Eternas LP utiliza cookies y tecnologías similares en el sitio web.',
    secciones: [
      {
        titulo: '1. ¿Qué son las cookies?',
        parrafos: [
          'Son pequeños archivos que se almacenan en tu dispositivo cuando navegas por el sitio y permiten recordar información sobre tu visita.',
        ],
      },
      {
        titulo: '2. Cookies que utilizamos',
        lista: [
          'Cookies necesarias: permiten el funcionamiento básico del sitio, el carrito de compras y la sesión.',
          'Cookies de preferencias: recuerdan tus elecciones para mejorar la experiencia.',
          'Cookies de medición: si se habilitan, permiten conocer estadísticas de uso de forma agregada.',
        ],
      },
      {
        titulo: '3. Cómo gestionarlas',
        parrafos: [
          'Puedes configurar tu navegador para bloquear o eliminar cookies. Algunas funciones del sitio, como el carrito de compras, podrían dejar de funcionar correctamente.',
        ],
      },
    ],
  },
  {
    slug: 'pqrs',
    titulo: 'PQRS / Servicio al Cliente',
    actualizado: 'diciembre de 2026',
    intro:
      'Ponemos a tu disposición canales para presentar peticiones, quejas, reclamos o sugerencias relacionadas con nuestros productos y servicios.',
    secciones: [
      {
        titulo: '1. Canales de atención',
        lista: [
          `Correo electrónico: ${CONTACTO}`,
          `Teléfono / WhatsApp: ${TELEFONO}`,
          `Dirección: ${DIRECCION}, Palmira, Valle del Cauca`,
          'Instagram: @floreseternaslp_palmira',
        ],
      },
      {
        titulo: '2. Qué debes incluir',
        lista: [
          'Nombre completo y datos de contacto.',
          'Número de pedido o referencia de la compra, si aplica.',
          'Descripción clara de la solicitud, queja o reclamo y soportes adjuntos.',
        ],
      },
      {
        titulo: '3. Tiempos de respuesta',
        parrafos: [
          'Confirmaremos el recibo de tu solicitud y daremos respuesta en los términos establecidos por la legislación colombiana vigente. Las quejas y reclamos se atenderán dentro de los quince (15) días hábiles siguientes a su recepción.',
        ],
      },
    ],
  },
]
