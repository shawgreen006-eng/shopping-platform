#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[[ $EUID == 0 && $PWD == /opt/coursework-shop/deploy ]] || { echo '请在 /opt/coursework-shop/deploy 使用 sudo bash start.sh'; exit 1; }
certbot() {
    docker run --rm -v "$PWD/runtime/acme:/var/www/acme" -v "$PWD/runtime/certs:/etc/letsencrypt" certbot/certbot:latest "$@"
}
if [[ ${1:-} == renew ]]; then
    certbot renew --quiet
    docker compose exec -T web nginx -t
    docker compose exec -T web nginx -s reload
    exit
fi
ip=${1:?请输入服务器公网 IPv4 地址}
email=${2:?请输入证书联系邮箱}
python3 -c 'import ipaddress, sys; ip=ipaddress.IPv4Address(sys.argv[1]); sys.exit(not ip.is_global or ip.is_multicast)' "$ip" || { echo '需要公网 IPv4'; exit 1; }
docker compose version
[[ -e .env ]] || sh create-env.sh
mkdir -p runtime/{tls,acme,certs}
docker compose up -d --build
docker pull certbot/certbot:latest
certbot certonly --non-interactive --agree-tos --email "$email" --preferred-profile shortlived \
    --webroot -w /var/www/acme --ip-address "$ip" --cert-name "$ip" --keep-until-expiring
sed "s/PUBLIC_IP/$ip/g" web/https.template > runtime/tls/site.conf
docker compose exec -T web nginx -t
docker compose exec -T web nginx -s reload
cat >/etc/systemd/system/coursework-renew.service <<'UNIT'
[Unit]
Description=Renew shop IP certificate
After=docker.service network-online.target
[Service]
Type=oneshot
ExecStart=/bin/bash /opt/coursework-shop/deploy/start.sh renew
UNIT
cat >/etc/systemd/system/coursework-renew.timer <<'UNIT'
[Unit]
Description=Check shop certificate twice daily
[Timer]
OnCalendar=*-*-* 00,12:15:00
Persistent=true
RandomizedDelaySec=1200
[Install]
WantedBy=timers.target
UNIT
systemctl daemon-reload
systemctl enable --now coursework-renew.timer
for route in / /api/products /api/account/session; do
    for attempt in {1..11}; do
        curl -fsS --max-time 10 --resolve "$ip:443:127.0.0.1" "https://$ip$route" -o /dev/null && break
        [[ $attempt -lt 11 ]] || exit 1
        sleep 4
    done
done
echo "本机 HTTPS 检查通过，请从校园网访问 https://$ip/"
