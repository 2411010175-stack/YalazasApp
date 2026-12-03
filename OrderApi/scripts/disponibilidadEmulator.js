const {initializeApp, deleteApp} = require('firebase-admin/app');
const {getAuth} = require('firebase-admin/auth');
const {getFirestore, FieldValue} = require('firebase-admin/firestore');

const projectId = 'yalazas-5fc9a';
const uid = 'mesero-disponibilidad';
const productId = 'alitas-prueba';
const ingredientId = 'alitas-prueba';

function exigirEmuladoresLocales() {
  for (const name of ['FIREBASE_AUTH_EMULATOR_HOST', 'FIRESTORE_EMULATOR_HOST']) {
    const host = process.env[name] || '';
    if (!/^((127\.0\.0\.1)|(localhost)):\d+$/.test(host)) {
      throw new Error(`${name} debe apuntar a un emulador local. No se escribirá en Firebase publicado.`);
    }
  }
}

async function preparar(auth, db) {
  const pedidos = await db.collection('orders').limit(1).get();
  if (!pedidos.empty) throw new Error('El emulador ya tiene pedidos. Reinícialo para comenzar una prueba limpia.');
  await auth.createUser({
    uid, email: 'mesero.prueba@yalazas.test', password: 'MeseroPrueba2026!', displayName: 'Mesero de prueba',
  });
  await Promise.all([
    db.collection('users').doc(uid).set({
      uid, email: 'mesero.prueba@yalazas.test', role: 'MESERO', name: 'Mesero de prueba', active: true,
    }),
    db.collection('settings').doc('salon').set({tableNumbers: [1, 2], updatedAt: FieldValue.serverTimestamp()}),
    db.collection('products').doc(productId).set({
      id: productId, name: 'Alitas de prueba', description: 'Producto del emulador',
      price: 15, category: 'Alitas', isAvailable: true, available: true,
      allowsSauces: false, maxSauces: 0, availableSauces: [], imageUrl: '',
    }),
    db.collection('recipes').doc(productId).set({
      productId, ingredients: [{ingredientId, quantity: 6}], sauceSlotsMl: [], sauceIngredients: {},
    }),
    db.collection('ingredients').doc(ingredientId).set({
      id: ingredientId, name: 'Alitas de prueba', unit: 'u', stock: 24,
      lowThreshold: 12, pauseThreshold: 0, lastConsumedOrderId: '',
    }),
  ]);
  console.log('Datos listos en emuladores locales.');
  console.log('Usuario: mesero.prueba@yalazas.test');
  console.log('Contraseña de prueba: MeseroPrueba2026!');
  console.log('Mesa: 1 o 2; producto: Alitas de prueba; cantidad: 1; stock inicial: 24.');
}

async function verificar(db) {
  const [pedidos, insumo] = await Promise.all([
    db.collection('orders').where('serviceType', '==', 'MESA').get(),
    db.collection('ingredients').doc(ingredientId).get(),
  ]);
  const propios = pedidos.docs.filter(doc => doc.get('waiterId') === uid);
  const stock = insumo.get('stock');
  const pedido = propios[0];
  const consumo = pedido?.get('inventoryUsage')?.[ingredientId];
  const correcto = propios.length === 1 && stock === 18 && consumo === 6 &&
    pedido.get('inventoryVersion') === 1 && pedido.get('inventoryRestored') === false;
  console.log(JSON.stringify({
    pedidosDelMesero: propios.length, ids: propios.map(doc => doc.id),
    stockInicial: 24, stockFinal: stock, consumoRegistrado: consumo ?? null,
    resultado: correcto ? 'APROBADA' : 'NO APROBADA',
  }, null, 2));
  if (!correcto) process.exitCode = 1;
}

async function main() {
  exigirEmuladoresLocales();
  const accion = process.argv[2];
  if (!['preparar', 'verificar'].includes(accion)) {
    throw new Error('Uso: node OrderApi/scripts/disponibilidadEmulator.js preparar|verificar');
  }
  const app = initializeApp({projectId}, 'disponibilidad-prueba');
  try {
    const db = getFirestore(app);
    if (accion === 'preparar') await preparar(getAuth(app), db);
    else await verificar(db);
  } finally {
    await deleteApp(app);
  }
}

main().catch(error => { console.error(error); process.exitCode = 1; });
