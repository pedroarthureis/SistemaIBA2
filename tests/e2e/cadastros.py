"""Teste local com banco temporário no PostgreSQL de testes, porta 55437."""
import os
import secrets
import subprocess
import time
import uuid
from pathlib import Path
from urllib.request import ProxyHandler, build_opener

import psycopg2
from playwright.sync_api import sync_playwright, expect

RAIZ = Path(__file__).resolve().parents[2]
BASE = "http://127.0.0.1:18181"


def exercitar(page, rota, entidade, tipo):
    page.click(f'[data-page="{rota}"]')
    form = page.locator(f"#{entidade}Form")
    form.wait_for()
    page.wait_for_selector(f"#{rota}List tr")
    nome = "Exemplo " + uuid.uuid4().hex[:7]
    page.fill("#nome", nome)
    page.fill("#cpf", "00000000000")
    form.locator("[type=submit]").click()
    assert page.locator("#cpf").evaluate("el => !el.validity.valid")
    page.select_option("#nacionalidade", "ESTRANGEIRA")
    expect(page.locator("#cpf")).to_be_hidden()
    page.select_option("#tipoDocumento", tipo)
    numero = "EX" + uuid.uuid4().hex[:6].upper()
    page.fill("#numeroDocumento", numero)
    with page.expect_response(lambda r: r.url.endswith("/api/" + rota) and r.request.method == "POST") as res:
        form.locator("[type=submit]").click()
    assert res.value.status == 201
    row = page.locator("tbody tr").filter(has_text=nome)
    expect(row).to_contain_text(tipo)
    expect(row).not_to_contain_text(numero)
    expect(page.locator("#cpf")).to_be_visible()
    row.locator("button[title=Editar]").click()
    expect(page.locator("#numeroDocumento")).to_have_value(numero)
    expect(page.locator("#tipoDocumento")).to_have_value(tipo)
    page.fill("#nome", nome + " Editado")
    with page.expect_response(lambda r: "/api/" + rota + "/" in r.url and r.request.method == "PUT") as res:
        form.locator("[type=submit]").click()
    assert res.value.status == 200
    page.reload()
    page.get_by_text(nome + " Editado", exact=True).wait_for()
    print(f"OK • {rota} • CPF inválido bloqueado, cadastro com {tipo}, máscara, edição e persistência")


def verificar_api(page):
    def criar(rota, dados):
        token = page.request.get(BASE + "/auth/csrf").text()
        return page.request.post(BASE + "/api/" + rota, data={"nome": "Exemplo API", **dados},
                                 headers={"Origin": BASE, "X-CSRF-TOKEN": token})

    assert criar("alunos", {"cpf": "14538220620"}).status == 400  # CPF legado com máscara
    for rota in ["alunos", "professores"]:
        assert criar(rota, {"cpf": "00000000000"}).status == 400
        assert criar(rota, {"nacionalidade": "ESTRANGEIRA", "tipoDocumento": "RNE"}).status == 400
        assert criar(rota, {"cpf": "529.982.247-25"}).status == 201
        assert criar(rota, {"cpf": "52998224725"}).status == 400
        for tipo in ["RNE", "PASSAPORTE"]:
            dados = {"nacionalidade": "ESTRANGEIRA", "tipoDocumento": tipo, "numeroDocumento": "ab-43210"}
            assert criar(rota, dados).status == 201
            assert criar(rota, {**dados, "numeroDocumento": "AB43210"}).status == 400
        lista = page.request.get(BASE + "/api/" + rota).text()
        assert "52998224725" not in lista and "AB43210" not in lista and "145.382.206-20" not in lista
        print(f"OK • API de {rota} • CPF, RNE, passaporte, duplicidades e listagem mascarada")


def indicadores(page, db):
    page.click('[data-page="indicadores"]')
    expect(page.locator("#indAviso")).to_contain_text("Ainda não há matrículas")
    with db.cursor() as cur:
        cur.execute("insert into curso (nome) values ('Teologia'), ('História') returning id")
        teologia, historia = [r[0] for r in cur.fetchall()]
        cur.execute("select id from aluno order by id limit 4")
        a, b, c, d = [r[0] for r in cur.fetchall()]
        cur.executemany("""
            insert into matricula (aluno_id, curso_id, ano, semestre, status, data_matricula, created_at)
            values (%s, %s, %s, %s, %s, current_date, now())
        """, [(a, teologia, 2025, 1, "APROVADO"), (b, teologia, 2025, 1, "REPROVADO"),
              (c, teologia, 2025, 1, "TRANCADA"), (d, historia, 2025, 1, "APROVADO"),
              (a, historia, 2026, 2, "CURSANDO")])
    db.commit()
    dados = page.request.get(BASE + "/api/relatorios/indicadores").json()
    assert len(dados) == 3
    assert all(set(item) == {"cursoId", "curso", "ano", "semestre", "total", "aprovadas",
                             "reprovadas", "cursando", "trancadas"} for item in dados)
    page.reload()
    expect(page.locator("#indTotal")).to_have_text("5")
    expect(page.locator("#indTaxa")).to_have_text("66,7%")
    expect(page.locator("#indGrafico")).to_contain_text("Sem conclusões")
    expect(page.locator("#indTabela tbody tr")).to_have_count(3)
    page.select_option("#indCurso", label="Teologia")
    expect(page.locator("#indTaxa")).to_have_text("50%")
    with page.expect_download() as arquivo:
        page.click("#indCsv")
    csv = arquivo.value.path().read_text(encoding="utf-8-sig")
    assert "Teologia" in csv and "História" not in csv and "Exemplo" not in csv and "50%" in csv
    page.select_option("#indAno", "2026")
    expect(page.locator("#indAviso")).to_contain_text("Nenhuma matrícula")
    page.click("#indLimpar")
    page.select_option("#indSemestre", "2")
    expect(page.locator("#indTaxa")).to_have_text("—")
    expect(page.locator("#indCursando")).to_have_text("1")
    page.click("#indLimpar")
    page.set_viewport_size({"width": 1280, "height": 900})
    page.screenshot(path=RAIZ / "target/indicadores-desktop.png", full_page=True)
    page.set_viewport_size({"width": 390, "height": 844})
    page.wait_for_function("document.querySelector('.sidebar').offsetWidth <= 71")
    expect(page.locator('[data-page="indicadores"] span')).to_be_visible()
    page.screenshot(path=RAIZ / "target/indicadores-celular.png", full_page=True)
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
    page.set_viewport_size({"width": 1280, "height": 800})
    print("OK • indicadores • dados agregados, filtros, taxas, tela vazia, CSV e largura de celular")


def navegador(senha, db):
    with sync_playwright() as pw:
        browser = pw.chromium.launch(executable_path=os.getenv("IBA_TEST_CHROMIUM"))
        page = browser.new_page()
        page.set_default_timeout(15000)
        page.route("https://**/*", lambda route: route.abort())
        erros = []
        page.on("pageerror", lambda e: erros.append(str(e)))
        page.goto(BASE)
        page.wait_for_url("**/login.html")
        page.fill("#usuario", "iba_teste")
        page.fill("#senha", senha)
        page.locator("button").click()
        page.wait_for_selector("#sair")
        print("OK • login e página inicial no Chromium", browser.version)
        verificar_api(page)
        exercitar(page, "alunos", "aluno", "RNE")
        exercitar(page, "professores", "professor", "PASSAPORTE")
        indicadores(page, db)
        for rota in ["matriculas", "notas", "doacoes", "cursos", "materias", "dashboard"]:
            page.click(f'[data-page="{rota}"]')
            page.wait_for_selector("script#script-" + rota, state="attached")
            page.wait_for_load_state("networkidle")
        page.click("#sair")
        page.wait_for_url("**/login.html")
        assert page.request.get(BASE + "/api/alunos").status == 401
        print("OK • navegação, logout e bloqueio da API após saída")
        assert not erros, erros
        print("OK • nenhuma exceção JavaScript sem tratamento")
        browser.close()


def ambiente():
    # Não reutiliza DB_URL, credenciais administrativas ou bases da aplicação.
    senha_banco = os.environ["IBA_TEST_DB_PASSWORD"]
    config = dict(host="127.0.0.1", port=55437, user="iba", password=senha_banco)
    banco = "teste_iba_" + uuid.uuid4().hex
    controle = psycopg2.connect(**config, dbname="postgres")
    controle.autocommit = True
    controle.cursor().execute("CREATE DATABASE " + banco)
    try:
        db = psycopg2.connect(**config, dbname=banco)
        db.autocommit = True
        try:
            cur = db.cursor()
            cur.execute("SHOW server_version")
            print("PostgreSQL", cur.fetchone()[0])
            cur.execute("""
                CREATE TABLE professor (id bigint generated by default as identity primary key,
                    nome varchar(255) not null, cpf varchar(255) not null unique, status varchar(255));
                CREATE TABLE aluno (id bigint generated by default as identity primary key,
                    matricula varchar(255) not null unique, nome varchar(255) not null,
                    cpf varchar(255) unique, status varchar(255));
                INSERT INTO aluno (matricula, nome, cpf, status) VALUES
                    ('LEG01','Exemplo A',null,'ATIVO'),('LEG02','Exemplo B','145.382.206-20','ATIVO');
            """)
            for _ in range(2):
                cur.execute((RAIZ / "db/02_documentos.sql").read_text(encoding="utf-8"))
            cur.execute("select matricula, cpf from aluno order by matricula")
            assert cur.fetchall() == [("LEG01", None), ("LEG02", "145.382.206-20")]
            print("OK • migração aplicada duas vezes e cadastros legados preservados")
        finally:
            db.close()
        senha = secrets.token_urlsafe(24)
        env = {k: v for k, v in os.environ.items() if not k.startswith(("SPRING_", "IBA_", "DB_"))}
        env.update(DB_URL="jdbc:postgresql://127.0.0.1:55437/" + banco, DB_USER="iba", DB_PASSWORD=senha_banco,
                   IBA_ADMIN_USER="iba_teste", IBA_ADMIN_PASSWORD=senha, PORT="18181", IBA_PUBLIC_ORIGIN=BASE)
        jar = next((RAIZ / "target").glob("SistemaIBA-*.jar"))
        opener = build_opener(ProxyHandler({}))
        app = subprocess.Popen(["java", "-jar", str(jar), "--server.address=127.0.0.1"], env=env, cwd=RAIZ)
        try:
            for _ in range(90):
                if app.poll() is not None:
                    raise RuntimeError("A aplicação encerrou antes de ficar disponível.")
                try:
                    with opener.open(BASE + "/healthz", timeout=2) as resp:
                        if resp.read() == b"ok":
                            break
                except OSError:
                    pass
                time.sleep(1)
            else:
                raise RuntimeError("Tempo de inicialização excedido.")
            dados_teste = psycopg2.connect(**config, dbname=banco)
            try:
                navegador(senha, dados_teste)
            finally:
                dados_teste.close()
        finally:
            app.terminate()
            app.wait(timeout=45)
    finally:
        controle.cursor().execute("DROP DATABASE " + banco)
        controle.close()


if __name__ == "__main__":
    ambiente()
