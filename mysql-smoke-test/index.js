const mysql = require('mysql2/promise');

async function main() {
  const connection = await mysql.createConnection({
    host: '47.80.75.194',
    port: 3307,
    user: 'root',
    password: '2#RrrKVBUlCBRS-D',
    connectTimeout: 10000,
  });

  try {
    const [versionRows] = await connection.query('SELECT VERSION() AS version;');
    const [okRows] = await connection.query('SELECT 1 AS ok;');

    console.log(JSON.stringify({
      version: versionRows?.[0]?.version ?? null,
      ok: okRows?.[0]?.ok ?? null,
    }, null, 2));
  } finally {
    await connection.end();
  }
}

main().catch((error) => {
  console.error('SMOKE_TEST_FAILED');
  console.error(error && error.stack ? error.stack : error);
  process.exit(1);
});
