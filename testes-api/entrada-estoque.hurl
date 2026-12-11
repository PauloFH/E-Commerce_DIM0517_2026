POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 3001, "preco": 10}
HTTP 201

PUT {{base}}/loja/produto/3001/entrada
Content-Type: application/json
{"quantidade": 10}
HTTP 200
[Asserts]
jsonpath "$.codigo" == 3001
jsonpath "$.estoque" == 10

# a segunda entrada soma à primeira
PUT {{base}}/loja/produto/3001/entrada
Content-Type: application/json
{"quantidade": 5}
HTTP 200
[Asserts]
jsonpath "$.estoque" == 15

GET {{base}}/loja/produto/3001/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 15
