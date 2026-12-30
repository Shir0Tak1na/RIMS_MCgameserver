#!/usr/bin/env python3
"""RFM-005 local dedicated-server smoke harness (stdlib only)."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import socket
import struct
import subprocess
import sys
import threading
import time
from datetime import datetime, timezone
from pathlib import Path


def sha256_file(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def encode_varint(value: int) -> bytes:
    value &= 0xFFFFFFFF
    out = bytearray()
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            out.append(byte | 0x80)
        else:
            out.append(byte)
            return bytes(out)


def read_varint(read) -> int:
    result = 0
    for shift in range(0, 35, 7):
        raw = read(1)
        if len(raw) != 1:
            raise ConnectionError('unexpected EOF while reading VarInt')
        byte = raw[0]
        result |= (byte & 0x7F) << shift
        if not byte & 0x80:
            return result
    raise ValueError('VarInt is too long')


def encode_string(value: str) -> bytes:
    data = value.encode('utf-8')
    return encode_varint(len(data)) + data


def status_ping(host: str, port: int, timeout: float) -> dict:
    with socket.create_connection((host, port), timeout=timeout) as sock:
        sock.settimeout(timeout)
        read = sock.recv
        port_b = struct.pack('>H', port)
        handshake = encode_varint(0x00) + encode_varint(770) + encode_string(host) + port_b + encode_varint(1)
        sock.sendall(encode_varint(len(handshake)) + handshake)
        sock.sendall(encode_varint(1) + b'\x00')
        length = read_varint(read)
        body = b''
        while len(body) < length:
            chunk = sock.recv(length - len(body))
            if not chunk:
                raise ConnectionError('unexpected EOF while reading status response')
            body += chunk
        if body[0] != 0:
            raise ValueError(f'unexpected status packet id {body[0]}')
        import io
        stream = io.BytesIO(body[1:])
        json_len = read_varint(stream.read)
        payload = stream.read(json_len)
        return json.loads(payload.decode('utf-8'))


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument('--server-dir', required=True, type=Path)
    parser.add_argument('--launcher', default='fabric-server-launcher.jar')
    parser.add_argument('--port', type=int, default=25579)
    parser.add_argument('--ready-timeout', type=float, default=300.0)
    parser.add_argument('--stop-timeout', type=float, default=90.0)
    parser.add_argument('--report', type=Path)
    args = parser.parse_args()
    server_dir = args.server_dir.resolve()
    launcher = server_dir / args.launcher
    report_path = args.report or (server_dir / 'm0-smoke-report.json')
    console_path = server_dir / 'm0-smoke-console.log'
    errors: list[str] = []
    checks: list[dict] = []
    def check(name: str, ok: bool, detail: str) -> None:
        checks.append({'name': name, 'passed': bool(ok), 'detail': detail})
        if not ok:
            errors.append(f'{name}: {detail}')

    started = datetime.now(timezone.utc)
    if not launcher.is_file():
        print(f'ERROR: launcher not found: {launcher}', file=sys.stderr)
        return 2
    eula = (server_dir / 'eula.txt').read_text(encoding='utf-8') if (server_dir / 'eula.txt').is_file() else ''
    check('eula-accepted-for-test-server', 'eula=true' in eula, 'isolated test server eula.txt')
    mods = sorted((server_dir / 'mods').glob('*.jar'))
    check('rims-jar-installed', any(p.name.startswith('rims-') for p in mods), f'{len(mods)} mod JARs staged')
    check('fabric-api-installed', any(p.name.startswith('fabric-api-') for p in mods), 'Fabric API staged')
    command = ['java', '-Xms256M', '-Xmx1024M', '-Dfile.encoding=UTF-8', '-jar', str(launcher), 'nogui']
    report = {
        'startedAtUtc': started.isoformat(),
        'serverDir': str(server_dir),
        'command': command,
        'launcher': {'name': launcher.name, 'bytes': launcher.stat().st_size, 'sha256': sha256_file(launcher)},
        'mods': [{'name': p.name, 'bytes': p.stat().st_size, 'sha256': sha256_file(p)} for p in mods],
    }
    lines: list[str] = []
    lock = threading.Condition()
    with console_path.open('w', encoding='utf-8', newline='\n') as console:
        process = subprocess.Popen(command, cwd=server_dir, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding='utf-8', errors='replace', bufsize=1)
        def pump() -> None:
            assert process.stdout is not None
            for line in process.stdout:
                with lock:
                    lines.append(line.rstrip('\r\n'))
                    lock.notify_all()
                console.write(line)
                console.flush()
        reader = threading.Thread(target=pump, name='rims-smoke-console', daemon=True)
        reader.start()
        def snapshot() -> list[str]:
            with lock:
                return list(lines)
        def wait_for(predicate, timeout: float) -> bool:
            deadline = time.monotonic() + timeout
            with lock:
                while True:
                    if predicate(lines):
                        return True
                    remaining = deadline - time.monotonic()
                    if remaining <= 0 or process.poll() is not None:
                        return predicate(lines)
                    lock.wait(timeout=min(remaining, 0.5))
        ready = wait_for(lambda ls: any('Done (' in l and 'For help, type' in l for l in ls), args.ready_timeout)
        ready_at = datetime.now(timezone.utc)
        report['readySeconds'] = round((ready_at - started).total_seconds(), 3)
        check('dedicated-server-ready', ready, f'Done marker seen={ready}, {report["readySeconds"]}s after launch')
        if ready:
            time.sleep(1.0)
            try:
                status = status_ping('127.0.0.1', args.port, 10.0)
                report['statusPing'] = status
                version = status.get('version', {}).get('name')
                check('server-status-endpoint', True, f'version={version!r} players_online={status.get("players", {}).get("online")} max={status.get("players", {}).get("max")}')
                check('status-reports-minecraft-26.4.1', version == '26.4.1', f'version name={version!r}')
            except Exception as exc:
                check('server-status-endpoint', False, repr(exc))
            if process.stdin is not None:
                process.stdin.write('list\n')
                process.stdin.flush()
            saw_list = wait_for(lambda ls: any('players online' in l.lower() or 'There are 0 of a max' in l for l in ls), 10.0)
            check('console-command-responsive', saw_list, 'list command produced a player-list response')
            if process.stdin is not None:
                process.stdin.write('stop\n')
                process.stdin.flush()
        else:
            if process.stdin is not None:
                try:
                    process.stdin.write('stop\n')
                    process.stdin.flush()
                except OSError:
                    pass
        try:
            exit_code = process.wait(timeout=args.stop_timeout if ready else 15.0)
        except subprocess.TimeoutExpired:
            errors.append('server did not stop within timeout; terminating process tree')
            if os.name == 'nt':
                subprocess.run(['taskkill', '/F', '/T', '/PID', str(process.pid)], capture_output=True, check=False)
            else:
                process.kill()
            exit_code = process.wait(timeout=20.0)
        reader.join(timeout=5.0)
        check('clean-process-exit', exit_code == 0, f'exit code {exit_code}')
    output = snapshot()
    all_output = '\n'.join(output)
    check('rims-core-bootstrap-logged', 'RIMS core initialized: modId=rims, namespace=rims, modules=[rims-api, rims-services, rims-persistence, rims-data]' in all_output, 'RimsCore.onInitialize marker found')
    check('fabric-loader-confirms-rims-mod', bool(re.search(r'(?mi)^\s*-\s+rims\s+0\.1\.0-m0', all_output)), 'Fabric Loader mod list contains rims 0.1.0-m0')
    crash_lines = [l for l in output if any(marker in l for marker in ('Failed to start the minecraft server', 'FATAL', 'Incompatible mods found', 'Uncaught exception in thread "Server thread"', 'Crash report'))]
    check('no-fatal-startup-markers', not crash_lines, 'none' if not crash_lines else '; '.join(crash_lines[:3]))
    report.update({'finishedAtUtc': datetime.now(timezone.utc).isoformat(), 'exitCode': exit_code, 'checks': checks, 'passed': not errors, 'errors': errors, 'consoleLog': str(console_path), 'consoleTail': output[-25:]})
    report_path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Dedicated smoke {"PASSED" if report["passed"] else "FAILED"}; ready in {report.get("readySeconds")}s; exit={exit_code}; console={console_path}')
    for c in checks:
        print(f'  {"PASS" if c["passed"] else "FAIL"} {c["name"]}: {c["detail"]}')
    if not report['passed']:
        print('--- console tail ---')
        print('\n'.join(output[-30:]))
        return 1
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
