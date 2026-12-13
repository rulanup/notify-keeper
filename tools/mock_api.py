#!/usr/bin/env python3
"""本地 mock 服务：按《xxserver 接入文档》的契约实现 /api/v1/brief 等端点。

用法: python3 tools/mock_api.py [端口]   默认 18080
"""
import json
import sys
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, HTTPServer

NOW = datetime.now(timezone.utc)


def brief_payload():
    return {
        'text': '今日 AI 资讯集中在安全治理与模型发布。',
        'points': [
            {'no': 1, 'text': '前 OpenAI 与 Anthropic 安全人员推动立法减缓前沿 AI 开发。'},
            {'no': 2, 'text': 'OpenAI 推出 GPT-6.3 Astra，可原生理解视频和音频。'},
            {'no': 3, 'text': 'Mistral 发布 Vibe Plans 与 API 定价更新。'},
        ],
        'freebies': [
            {
                'no': 1,
                'title': '89 Free AI APIs: 458 Models + Claude Code',
                'source': 'Google News·免费 AI 资源',
                'url': 'https://news.google.com/rss/articles/CBMi-demo1',
                'actions': [
                    {'type': 'link', 'label': '直达',
                     'url': 'https://news.google.com/rss/articles/CBMi-demo1', 'style': 'primary'},
                ],
            },
            {
                'no': 2,
                'title': 'DeepSeek API Pricing 2026: 0.15/1M Off-Peak',
                'source': 'Google News·免费 AI 资源',
                'url': 'https://news.google.com/rss/articles/CBMi-demo2',
                'actions': [
                    {'type': 'link', 'label': '直达',
                     'url': 'https://news.google.com/rss/articles/CBMi-demo2', 'style': 'default'},
                    {'type': 'copy', 'label': '未知类型应被忽略', 'url': 'https://x/y'},
                    {'type': 'link', 'label': '非 http 应被丢弃', 'url': 'javascript:alert(1)'},
                ],
            },
        ],
        'freebies_note': '免费资源以 API 额度与开源模型为主。',
        'source': 'llm',
        'model': 'hy4flash-free',
        'generated_at': NOW.strftime('%Y-%m-%dT%H:%M:%SZ'),
    }


def digest_payload():
    data = brief_payload()
    data['stats'] = {'sources_total': 14, 'sources_ok': 14, 'fetched': 370, 'kept': 115,
                     'dup_removed': 0, 'out_of_window': 228, 'filtered': 27}
    return data


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split('?')[0]
        if path == '/api/v1/brief':
            if 'format=text' in self.path:
                body = brief_payload()['text'].encode('utf-8')
                ctype = 'text/plain; charset=utf-8'
            else:
                body = json.dumps(brief_payload(), ensure_ascii=False).encode('utf-8')
                ctype = 'application/json; charset=utf-8'
        elif path == '/api/v1/digest':
            body = json.dumps(digest_payload(), ensure_ascii=False).encode('utf-8')
            ctype = 'application/json; charset=utf-8'
        elif path == '/healthz':
            body = json.dumps({'status': 'ok', 'date': NOW.strftime('%Y-%m-%d'),
                               'generated_at': NOW.strftime('%Y-%m-%dT%H:%M:%SZ')},
                              ensure_ascii=False).encode('utf-8')
            ctype = 'application/json; charset=utf-8'
        else:
            self.send_error(404, 'not found')
            return
        self.send_response(200)
        self.send_header('Content-Type', ctype)
        self.send_header('Content-Length', str(len(body)))
        self.send_header('Cache-Control', 'no-store')
        self.send_header('Access-Control-Allow-Origin', '*')
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, fmt, *args):
        sys.stderr.write('[mock] ' + fmt % args + chr(10))


if __name__ == '__main__':
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 18080
    print('mock 接口: http://127.0.0.1:' + str(port) + '/api/v1/brief')
    HTTPServer(('0.0.0.0', port), Handler).serve_forever()
