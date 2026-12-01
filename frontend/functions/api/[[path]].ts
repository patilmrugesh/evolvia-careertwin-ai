interface Env {
  BACKEND_ORIGIN: string;
}

const UPSTREAM_TIMEOUT_MS = 55_000;

export const onRequest: PagesFunction<Env> = async (context) => {
  const { request, env } = context;
  if (!env.BACKEND_ORIGIN) {
    return new Response(
      JSON.stringify({ status: 503, code: 'PROXY_UNCONFIGURED', message: 'BACKEND_ORIGIN is not configured.' }),
      { status: 503, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } }
    );
  }

  const url = new URL(request.url);
  const isAllowedPath = url.pathname.startsWith('/api/v1/') || url.pathname === '/actuator/health';
  if (!isAllowedPath) {
    return new Response(
      JSON.stringify({ status: 404, code: 'NOT_FOUND', message: 'Route not exposed through API proxy.' }),
      { status: 404, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } }
    );
  }

  const targetUrl = `${env.BACKEND_ORIGIN.replace(/\/$/, '')}${url.pathname}${url.search}`;

  const headers = new Headers(request.headers);
  headers.delete('host');
  headers.delete('x-forwarded-host');
  headers.delete('x-forwarded-for');
  headers.delete('forwarded');
  headers.delete('x-real-ip');
  headers.delete('true-client-ip');

  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), UPSTREAM_TIMEOUT_MS);

  try {
    const upstream = await fetch(targetUrl, {
      method: request.method,
      headers,
      body: request.method === 'GET' || request.method === 'HEAD' ? undefined : request.body,
      redirect: 'manual',
      signal: controller.signal,
    });

    const respHeaders = new Headers(upstream.headers);
    respHeaders.set('Cache-Control', 'no-store, no-cache, must-revalidate');
    return new Response(upstream.body, {
      status: upstream.status,
      statusText: upstream.statusText,
      headers: respHeaders,
    });
  } catch {
    return new Response(
      JSON.stringify({
        status: 503,
        code: 'BACKEND_UNAVAILABLE',
        message: 'Backend service is waking up or temporarily unavailable. Please retry in a few seconds.',
      }),
      { status: 503, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } }
    );
  } finally {
    clearTimeout(timeoutId);
  }
};
