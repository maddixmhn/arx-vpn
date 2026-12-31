import {createPrivateKey, sign} from 'node:crypto'
import {readFileSync, writeFileSync} from 'node:fs'
import {pathToFileURL} from 'node:url'

export function envelope(data, privateKey) {
  if (privateKey.asymmetricKeyType !== 'ed25519') throw Error('Expected Ed25519')
  JSON.parse(data.toString('utf8'))
  return data.toString('base64') + '.' + sign(null, data, privateKey).toString('base64')
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const name = process.argv[2] === 'catalogue' ? 'catalogue' : 'feed'   // feed: versions up to 1.2.1
  const data = readFileSync(`content/${name}.json`)
  writeFileSync(`content/${name}.signed`, envelope(data, createPrivateKey(readFileSync(0))) + '\n')
}
