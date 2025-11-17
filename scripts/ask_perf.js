import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    scenarios: {
        steady: {
            executor: 'constant-arrival-rate',
            rate: Number(__ENV.RATE || 120),   // 目标 QPS
            timeUnit: '1s',
            duration: __ENV.DUR || '10m',
            preAllocatedVUs: Number(__ENV.VUS || 200),
            maxVUs: Number(__ENV.MAXVUS || 400),
        },
    },
    thresholds: {
        http_req_failed: ['rate<0.001'],
        http_req_duration: ['p(95)<200'],
    },
};

// 配置
const BASE = __ENV.BASE || 'http://localhost:8080';
const USERS = Number(__ENV.USERS || 50);          // 预创建的用户数（token 池大小）
const PASS  = __ENV.PASS || 'P@ssw0rd123';         // 注册/登录密码
const RL    = (__ENV.RL || 'off').toLowerCase();  // 如果你的接口限流开启，可设置 on

// setup 返回 { tokens: [..], usernames: [..] }，供 default 使用
export function setup() {
    const tokens = [];
    const names  = [];

    for (let i = 0; i < USERS; i++) {
        const username = `perf_${i}_${Math.floor(Math.random()*1e9)}`;

        // 1) 注册（容忍已存在 409）
        const regRes = http.post(`${BASE}/api/register`,
            JSON.stringify({ username, password: PASS }),
            { headers: { 'Content-Type': 'application/json' } }
        );

        if (![200, 201, 409].includes(regRes.status)) {
            console.error(`register fail: ${username} -> ${regRes.status} ${regRes.body}`);
        }

        // 2) 登录拿 token
        const loginRes = http.post(`${BASE}/api/login`,
            JSON.stringify({ username, password: PASS }),
            { headers: { 'Content-Type': 'application/json' } }
        );

        if (loginRes.status !== 200) {
            console.error(`login fail: ${username} -> ${loginRes.status} ${loginRes.body}`);
            continue;
        }
        const body = JSON.parse(loginRes.body);
        const token = (body.token || body.jwt || body.access_token || body.Authorization || body['Authorization']);

        if (!token) {
            console.error(`login ok but no token in body keys: ${Object.keys(body)}`);
            continue;
        }

        tokens.push(token);
        names.push(username);

        // 如果你的 /login 有 IP 限流（你项目注解是 10/300s），且你没关限流，就必须慢一点
        if (RL === 'on') sleep(0.5);
    }

    if (tokens.length === 0) {
        throw new Error('no tokens created, cannot run test');
    }

    console.log(`prepared tokens: ${tokens.length}/${USERS}`);
    return { tokens, names };
}

// 每个迭代使用一个 token（轮询），401/403 自动重登一次
export default function (data) {
    const i = __ITER % data.tokens.length;
    let token = data.tokens[i];
    const username = data.names[i];

    let r = ask(token);
    if (r.status === 401 || r.status === 403) {
        // 自动刷新：再登录一次
        const newToken = relogin(username, PASS);
        if (newToken) {
            data.tokens[i] = newToken;
            token = newToken;
            r = ask(token); // retry
        }
    }

    check(r, {
        'ask 200': (x) => x.status === 200,
    });
}

function ask(token) {
    return http.post(`${BASE}/api/ask`,
        JSON.stringify({ question: `q-${__ITER % 100}` }),
        {
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`,
            },
            tags: { name: 'ask' },
        }
    );
}

function relogin(username, password) {
    const res = http.post(`${BASE}/api/login`,
        JSON.stringify({ username, password }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    if (res.status !== 200) {
        console.error(`relogin fail: ${username} -> ${res.status}`);
        return null;
    }
    const body = JSON.parse(res.body);
    return (body.token || body.jwt || body.access_token || body.Authorization || body['Authorization']) || null;
}
